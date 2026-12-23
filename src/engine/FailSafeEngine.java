package engine;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import model.InputType;
import model.ScanResult;


public class FailSafeEngine implements ThreatEngine {

    public static final long DEFAULT_TIMEOUT_MS = 5000;

    
    private static final ExecutorService POOL = Executors.newCachedThreadPool(task -> {
        Thread thread = new Thread(task, "failsafe-worker");
        thread.setDaemon(true);
        return thread;
    });

    private final ThreatEngine delegate; 
    private final InputType type;         
    private final long timeoutMs;       

    public FailSafeEngine(ThreatEngine delegate, InputType type) {
        this(delegate, type, DEFAULT_TIMEOUT_MS);
    }

    public FailSafeEngine(ThreatEngine delegate, InputType type, long timeoutMs) {
        this.delegate = delegate;
        this.type = type;
        this.timeoutMs = (timeoutMs > 0) ? timeoutMs : DEFAULT_TIMEOUT_MS;
    }

    @Override
    public ScanResult analyze(String input) {
        try {
            // 1. Nothing to check.
            if (input == null || input.trim().isEmpty()) {
                return ScanResult.notVerified(input, type, "Empty input");
            }

            // 2. No engine given.
            if (delegate == null) {
                return ScanResult.notVerified(input, type, "No analysis engine available");
            }

            // 3. Run the real engine in the background.
            Future<ScanResult> future = POOL.submit(() -> delegate.analyze(input));

            try {
                // 4. Wait, but not forever.
                ScanResult result = future.get(timeoutMs, TimeUnit.MILLISECONDS);

                if (result == null) {
                    return ScanResult.notVerified(input, type, "Engine returned no result");
                }
                return result;

            } catch (TimeoutException e) {
                future.cancel(true);
                return ScanResult.notVerified(input, type,
                        "Timeout: the analysis took more than " + timeoutMs + " ms");

            } catch (InterruptedException e) {
                future.cancel(true);
                Thread.currentThread().interrupt(); // keep the interrupt flag
                return ScanResult.notVerified(input, type, "Analysis was interrupted");

            } catch (ExecutionException e) {
                Throwable cause = (e.getCause() != null) ? e.getCause() : e;
                return ScanResult.notVerified(input, type,
                        "Internal error: " + cause.getClass().getSimpleName());
            }

        } catch (Exception e) {
            
            return ScanResult.notVerified(input, type,
                    "Unexpected error: " + e.getClass().getSimpleName());
        }
    }
}
