package service;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import engine.ThreatEngine;
import model.CsvRow;
import model.InputType;
import model.ScanResult;

/**
 * Sprint 2: checks every CSV row in parallel with a thread pool.
 *
 * How it works:
 *   - A ThreadPoolExecutor with a configurable number of worker threads
 *     receives one task per row.
 *   - Each task writes its result into its own slot of a results array
 *     (slot = row index), so the final order is always the CSV order,
 *     no matter which thread finishes first.
 *   - Shared state is thread-safe:
 *       * an AtomicInteger counts the finished rows,
 *       * the history log is a CopyOnWriteArrayList,
 *       * every result slot is written by exactly one task and is only
 *         read after all tasks have finished (Future.get gives the
 *         happens-before guarantee).
 *   - The rule engines themselves are stateless, so the same engine
 *     object can safely be used by all worker threads at once.
 *   - cancel() stops the pool without blocking the caller. Rows that
 *     never ran are reported as "Not Verified" (never as safe).
 *
 * This class contains no GUI code. The listener is called from worker
 * threads, so the GUI must forward the events to the Swing event
 * dispatch thread (MainWindow does this with SwingWorker.publish).
 */
public class ConcurrentBatchScanService {

    /** Receives the progress of the scan. Called from worker threads. */
    public interface Listener {
        /** A worker thread has started checking this row. */
        default void onStart(int index) {
        }

        /**
         * One row is finished.
         *
         * @param index  position of the row in the list (starts at 0)
         * @param result the result of that row
         * @param done   how many rows are finished now
         * @param total  how many rows exist in total
         */
        void onResult(int index, ScanResult result, int done, int total);
    }

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    private final ThreatEngine urlEngine;
    private final ThreatEngine messageEngine;

    /** Thread-safe history log: one line per finished row. */
    private final List<String> history = new CopyOnWriteArrayList<>();

    /** Thread-safe counter of finished rows. */
    private final AtomicInteger completedCount = new AtomicInteger(0);

    private volatile boolean cancelled;
    private volatile ThreadPoolExecutor pool;
    private volatile List<Future<?>> futures = Collections.emptyList();

    public ConcurrentBatchScanService(ThreatEngine urlEngine,
                                      ThreatEngine messageEngine) {
        this.urlEngine = urlEngine;
        this.messageEngine = messageEngine;
    }

    /**
     * Scans all rows in parallel and returns the results in CSV order.
     * Blocks the calling thread until every row is finished or the scan
     * is cancelled; the GUI therefore runs this inside a SwingWorker.
     *
     * @param threadCount size of the thread pool (clamped to 1..64)
     */
    public List<ScanResult> scanAll(List<CsvRow> rows, int threadCount,
                                    Listener listener) {
        List<ScanResult> results = new ArrayList<>();
        if (rows == null || rows.isEmpty()) {
            return results;
        }

        int total = rows.size();
        int threads = Math.max(1, Math.min(64, threadCount));
        cancelled = false;
        completedCount.set(0);

        ScanResult[] slots = new ScanResult[total];
        AtomicBoolean[] reported = new AtomicBoolean[total];
        for (int i = 0; i < total; i++) {
            reported[i] = new AtomicBoolean(false);
        }

        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                threads, threads, 0L, TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>(), workerFactory());
        pool = executor;

        List<Future<?>> submitted = new ArrayList<>(total);
        futures = submitted;
        for (int i = 0; i < total; i++) {
            final int index = i;
            submitted.add(executor.submit(() -> {
                if (listener != null) {
                    listener.onStart(index);
                }
                ScanResult result = scanOne(rows.get(index));
                slots[index] = result;
                report(index, result, total, reported, listener);
                return null;
            }));
        }

        // Wait for every task. A task that was cancelled before it could
        // run never reports itself, so we report it here instead:
        // "Not Verified", never safe.
        for (int i = 0; i < total; i++) {
            try {
                submitted.get(i).get();
            } catch (CancellationException e) {
                reportCancelled(i, rows.get(i), slots, total, reported, listener);
            } catch (ExecutionException e) {
                reportCancelled(i, rows.get(i), slots, total, reported, listener);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                cancel();
                reportCancelled(i, rows.get(i), slots, total, reported, listener);
            }
            if (slots[i] == null) {
                slots[i] = ScanResult.notVerified(rows.get(i).getContent(),
                        rows.get(i).getTypeOrUrl(), "Cancelled by user");
            }
        }

        executor.shutdown();
        try {
            executor.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        Collections.addAll(results, slots);
        return results;
    }

    /**
     * Cancels the running scan. Returns immediately (non-blocking):
     * queued tasks are dropped, running tasks are interrupted, and every
     * unfinished row is reported as "Not Verified".
     */
    public void cancel() {
        cancelled = true;
        for (Future<?> future : futures) {
            future.cancel(true);
        }
        ThreadPoolExecutor executor = pool;
        if (executor != null) {
            executor.shutdownNow();
        }
    }

    public boolean isCancelled() {
        return cancelled;
    }

    /** How many rows are finished in the current/last scan. */
    public int getCompletedCount() {
        return completedCount.get();
    }

    /** A snapshot of the thread-safe history log. */
    public List<String> getHistory() {
        return Collections.unmodifiableList(new ArrayList<>(history));
    }

    public void clearHistory() {
        history.clear();
    }

    // ------------------------------------------------------------------

    /** Reports a finished row exactly once and updates the shared state. */
    private void report(int index, ScanResult result, int total,
                        AtomicBoolean[] reported, Listener listener) {
        if (!reported[index].compareAndSet(false, true)) {
            return; // already reported (can happen after cancellation)
        }
        int done = completedCount.incrementAndGet();
        history.add(LocalTime.now().format(TIME_FORMAT)
                + " [" + Thread.currentThread().getName() + "]"
                + " row " + (index + 1) + " -> " + result.getRiskLevel());
        if (listener != null) {
            listener.onResult(index, result, done, total);
        }
    }

    private void reportCancelled(int index, CsvRow row, ScanResult[] slots,
                                 int total, AtomicBoolean[] reported,
                                 Listener listener) {
        if (slots[index] == null) {
            slots[index] = ScanResult.notVerified(row.getContent(),
                    row.getTypeOrUrl(), "Cancelled by user");
        }
        report(index, slots[index], total, reported, listener);
    }

    /** Checks one row; same rules as the sequential BatchScanService. */
    private ScanResult scanOne(CsvRow row) {
        try {
            if (cancelled || Thread.currentThread().isInterrupted()) {
                return ScanResult.notVerified(row.getContent(),
                        row.getTypeOrUrl(), "Cancelled by user");
            }
            if (row.hasProblem()) {
                return ScanResult.notVerified(row.getContent(),
                        row.getTypeOrUrl(), row.getProblem());
            }

            ThreatEngine engine = (row.getType() == InputType.MESSAGE)
                    ? messageEngine
                    : urlEngine;

            if (engine == null) {
                return ScanResult.notVerified(row.getContent(),
                        row.getTypeOrUrl(), "No analysis engine available");
            }

            ScanResult result = engine.analyze(row.getContent());
            if (result == null) {
                return ScanResult.notVerified(row.getContent(),
                        row.getTypeOrUrl(), "The engine returned no result");
            }
            return result;

        } catch (Exception e) {
            // A broken row must never stop the whole batch.
            return ScanResult.notVerified(row.getContent(),
                    row.getTypeOrUrl(),
                    "Unexpected error: " + e.getClass().getSimpleName());
        }
    }

    /** Names the worker threads, which makes the history log readable. */
    private ThreadFactory workerFactory() {
        AtomicInteger number = new AtomicInteger(1);
        return task -> {
            Thread thread = new Thread(task,
                    "scan-worker-" + number.getAndIncrement());
            thread.setDaemon(true);
            return thread;
        };
    }
}
