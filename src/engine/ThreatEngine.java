package engine;

import model.ScanResult;

/**
 * The common contract of every detection engine.
 *
 * The GUI only knows this interface, so the detection rules can be
 * changed or replaced without touching the window code.
 */
public interface ThreatEngine {

    /**
     * Checks one URL or one message and returns the result.
     *
     * Implementations should never return null and should not throw
     * exceptions for bad input. The FailSafeEngine adds a second safety net.
     */
    ScanResult analyze(String input);
}
