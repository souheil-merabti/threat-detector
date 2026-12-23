package service;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import engine.ThreatEngine;
import engine.UrlRuleEngine;
import message.MessageRuleEngine;
import model.CsvRow;
import model.InputType;
import model.RiskLevel;
import model.ScanResult;

/**
 * Sprint 2 tests for the parallel batch scan. Run with:
 *   java -cp out service.ConcurrentBatchScanTest
 */
public class ConcurrentBatchScanTest {

    private static int passed;
    private static int failed;

    public static void main(String[] args) throws Exception {
        testDatasetParallel();
        testParallelEqualsSequential();
        testPoolSizes();
        testCancellation();

        System.out.println();
        System.out.println(passed + "/" + (passed + failed) + " passed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    /** The official dataset, checked with 4 threads, stays 10/10. */
    private static void testDatasetParallel() throws Exception {
        List<CsvRow> rows = CsvLoader.load(new File("data/project_test_dataset.csv"));
        ConcurrentBatchScanService service = new ConcurrentBatchScanService(
                new UrlRuleEngine(), new MessageRuleEngine());

        Set<Integer> doneValues = ConcurrentHashMap.newKeySet();
        AtomicInteger started = new AtomicInteger(0);
        List<ScanResult> results = service.scanAll(rows, 4,
                new ConcurrentBatchScanService.Listener() {
                    @Override
                    public void onStart(int index) {
                        started.incrementAndGet();
                    }

                    @Override
                    public void onResult(int index, ScanResult result,
                                         int done, int total) {
                        doneValues.add(done);
                    }
                });

        boolean allMatch = results.size() == rows.size();
        for (int i = 0; i < rows.size(); i++) {
            if (results.get(i).getRiskLevel() != rows.get(i).getExpected()) {
                allMatch = false;
            }
        }
        check("Dataset parallel (4 threads) matches expected, in order", allMatch);
        check("Every row reported exactly once (done = 1..10)",
                doneValues.size() == 10);
        check("Atomic counter = 10", service.getCompletedCount() == 10);
        check("History log has 10 lines", service.getHistory().size() == 10);
        check("onStart called for started rows", started.get() > 0);
    }

    /** Parallel results must be identical to the sequential Sprint 1 scan. */
    private static void testParallelEqualsSequential() {
        List<CsvRow> rows = generatedRows(500);
        BatchScanService sequential = new BatchScanService(
                new UrlRuleEngine(), new MessageRuleEngine());
        ConcurrentBatchScanService parallel = new ConcurrentBatchScanService(
                new UrlRuleEngine(), new MessageRuleEngine());

        List<ScanResult> expected = sequential.scanAll(rows, null);
        List<ScanResult> actual = parallel.scanAll(rows, 8, null);

        boolean same = expected.size() == actual.size();
        for (int i = 0; same && i < expected.size(); i++) {
            same = expected.get(i).getRiskLevel() == actual.get(i).getRiskLevel()
                    && expected.get(i).getReasonsText()
                            .equals(actual.get(i).getReasonsText());
        }
        check("500 rows: parallel (8 threads) = sequential", same);
        check("500 rows: counter and history complete",
                parallel.getCompletedCount() == 500
                        && parallel.getHistory().size() == 500);

        Set<String> workers = new HashSet<>();
        for (String line : parallel.getHistory()) {
            workers.add(line.substring(line.indexOf('['), line.indexOf(']')));
        }
        check("Several worker threads really worked (" + workers.size() + ")",
                workers.size() > 1);
    }

    /** Every pool size gives the same, correct results. */
    private static void testPoolSizes() {
        List<CsvRow> rows = generatedRows(200);
        for (int threads : new int[] {1, 2, 4, 8, 16}) {
            ConcurrentBatchScanService service = new ConcurrentBatchScanService(
                    new UrlRuleEngine(), new MessageRuleEngine());
            List<ScanResult> results = service.scanAll(rows, threads, null);
            boolean ok = results.size() == 200
                    && service.getCompletedCount() == 200
                    && results.stream().noneMatch(r -> r == null);
            check("Pool size " + threads + " correct", ok);
        }
    }

    /**
     * Cancelling a slow scan returns quickly, every row still gets a
     * result, and unfinished rows are Not Verified (never safe).
     */
    private static void testCancellation() throws Exception {
        ThreatEngine slow = input -> {
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return ScanResult.notVerified(input, InputType.URL, "Interrupted");
            }
            return new UrlRuleEngine().analyze(input);
        };
        ConcurrentBatchScanService service =
                new ConcurrentBatchScanService(slow, slow);
        List<CsvRow> rows = generatedRows(200);

        List<ScanResult> holder = new ArrayList<>();
        Thread scanThread = new Thread(
                () -> holder.addAll(service.scanAll(rows, 4, null)));
        long start = System.currentTimeMillis();
        scanThread.start();
        Thread.sleep(150);
        service.cancel(); // must not block
        scanThread.join(5000);
        long elapsed = System.currentTimeMillis() - start;

        long cancelled = holder.stream()
                .filter(r -> r.getRiskLevel() == RiskLevel.NOT_VERIFIED)
                .count();
        check("Cancel: scan thread finished (" + elapsed + " ms)",
                !scanThread.isAlive() && elapsed < 5000);
        check("Cancel: all 200 rows have a result", holder.size() == 200);
        check("Cancel: unfinished rows are Not Verified (" + cancelled + ")",
                cancelled > 100);
        check("Cancel: counter and history complete",
                service.getCompletedCount() == 200
                        && service.getHistory().size() == 200);
    }

    /** A deterministic mix of URLs and messages. */
    static List<CsvRow> generatedRows(int count) {
        String[] samples = {
            "https://www.example.edu/courses",
            "http://192.168.1.50/portal/update",
            "http://brand.account-security.example-portal.net/login",
            "https://www.google.com/search",
            "URGENT! Verify your password immediately",
            "Your appointment is confirmed for tomorrow",
            "You won a prize, claim your reward now",
            "Please review your account statement"
        };
        List<CsvRow> rows = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String content = samples[i % samples.length];
            InputType type = content.startsWith("http")
                    ? InputType.URL : InputType.MESSAGE;
            rows.add(new CsvRow(String.valueOf(i + 1), type, content, null, null));
        }
        return rows;
    }

    private static void check(String name, boolean ok) {
        System.out.println((ok ? "OK    " : "FAIL  ") + name);
        if (ok) {
            passed++;
        } else {
            failed++;
        }
    }
}
