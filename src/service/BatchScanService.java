package service;

import java.util.ArrayList;
import java.util.List;

import engine.ThreatEngine;
import model.CsvRow;
import model.InputType;
import model.ScanResult;

/**
 * Checks every CSV row, one after the other.
 *
 * This class contains no GUI code. It receives the rules engines and a
 * listener, and calls the listener after each row is finished.
 *
 * The GUI runs this whole service inside a SwingWorker. That way the
 * window stays responsive while the rows are being checked.
 */
public class BatchScanService {

    /**
     * Receives the result of one row.
     */
    public interface Listener {
        /**
         * @param index  position of the row in the list (starts at 0)
         * @param result the result of that row
         * @param done   how many rows are finished now
         * @param total  how many rows exist in total
         */
        void onResult(int index, ScanResult result, int done, int total);
    }

    private final ThreatEngine urlEngine;
    private final ThreatEngine messageEngine;

    public BatchScanService(ThreatEngine urlEngine, ThreatEngine messageEngine) {
        this.urlEngine = urlEngine;
        this.messageEngine = messageEngine;
    }

    /**
     * Scans all rows and returns the results in the same order as the rows.
     *
     * A null result is never returned: a failed row becomes "Not Verified".
     */
    public List<ScanResult> scanAll(List<CsvRow> rows, Listener listener) {
        List<ScanResult> results = new ArrayList<>();

        if (rows == null || rows.isEmpty()) {
            return results;
        }

        int total = rows.size();

        for (int i = 0; i < total; i++) {
            ScanResult result = scanOne(rows.get(i));
            results.add(result);

            if (listener != null) {
                listener.onResult(i, result, i + 1, total);
            }
        }

        return results;
    }

    /**
     * Checks one row.
     *
     * A row with a problem (bad type, empty content...) is not sent
     * to the engine: it is reported directly as "Not Verified".
     */
    private ScanResult scanOne(CsvRow row) {
        try {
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
}
