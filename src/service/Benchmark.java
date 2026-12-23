package service;

import java.util.List;

import engine.ThreatEngine;
import engine.UrlRuleEngine;
import message.MessageRuleEngine;
import model.CsvRow;
import model.ScanResult;

/**
 * Sprint 2 benchmark: different input sizes and thread pool sizes.
 * Run with:  java -cp out service.Benchmark
 *
 * Note: the local rules finish in microseconds, so with the real
 * engines alone the parallel speedup is almost impossible to measure.
 * To simulate a realistic check (for example an online API call that
 * takes a few milliseconds), the "delayed" runs add a fixed 5 ms
 * waiting time to every check. The last block uses the real engines
 * without delay on 10,000 rows.
 */
public class Benchmark {

    private static final long DELAY_MS = 5;

    public static void main(String[] args) {
        // Warm up the JVM so the first measurement is not distorted.
        run(ConcurrentBatchScanTest.generatedRows(200), 4, true);

        System.out.println("## Delayed checks (" + DELAY_MS
                + " ms per check, simulated API latency)");
        System.out.println();
        System.out.println("| Rows | Threads | Time (ms) | Rows/s | Speedup vs 1 thread |");
        System.out.println("|---:|---:|---:|---:|---:|");
        for (int rows : new int[] {100, 1000}) {
            double baseline = -1;
            for (int threads : new int[] {1, 2, 4, 8, 16}) {
                double ms = run(ConcurrentBatchScanTest.generatedRows(rows),
                        threads, true);
                if (baseline < 0) {
                    baseline = ms;
                }
                System.out.printf("| %d | %d | %.0f | %.0f | %.2fx |%n",
                        rows, threads, ms, rows / (ms / 1000.0), baseline / ms);
            }
        }

        System.out.println();
        System.out.println("## Real local rules, no artificial delay");
        System.out.println();
        System.out.println("| Rows | Threads | Time (ms) | Rows/s |");
        System.out.println("|---:|---:|---:|---:|");
        for (int threads : new int[] {1, 4, 16}) {
            double ms = run(ConcurrentBatchScanTest.generatedRows(10000),
                    threads, false);
            System.out.printf("| 10000 | %d | %.0f | %.0f |%n",
                    threads, ms, 10000 / (ms / 1000.0));
        }
    }

    private static double run(List<CsvRow> rows, int threads, boolean delayed) {
        ThreatEngine url = new UrlRuleEngine();
        ThreatEngine message = new MessageRuleEngine();
        if (delayed) {
            url = withDelay(url);
            message = withDelay(message);
        }
        ConcurrentBatchScanService service =
                new ConcurrentBatchScanService(url, message);
        long start = System.nanoTime();
        List<ScanResult> results = service.scanAll(rows, threads, null);
        double ms = (System.nanoTime() - start) / 1_000_000.0;
        if (results.size() != rows.size()) {
            throw new IllegalStateException("Missing results!");
        }
        return ms;
    }

    private static ThreatEngine withDelay(ThreatEngine delegate) {
        return input -> {
            try {
                Thread.sleep(DELAY_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return delegate.analyze(input);
        };
    }
}
