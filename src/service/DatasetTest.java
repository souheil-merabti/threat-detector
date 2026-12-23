package service;

import java.io.File;
import java.io.IOException;
import java.util.List;

import engine.FailSafeEngine;
import engine.ThreatEngine;
import engine.UrlRuleEngine;
import message.MessageRuleEngine;
import model.CsvRow;
import model.InputType;
import model.ScanResult;

/**
 * Checks the official test file WITHOUT opening the window.
 *
 * It does what the "Batch CSV" page does: it reads the CSV file, checks every
 * row with the same engines as the window, and compares the result of our
 * program with the column "expected_risk_level" of the file.
 *
 * Run it from the project folder. By default it uses
 * data/project_test_dataset.csv. You can give another file as argument.
 */
public class DatasetTest {

    public static void main(String[] args) throws IOException {
        String path = "data/project_test_dataset.csv";
        if (args.length > 0) {
            path = args[0];
        }

        // 1. Read the file.
        List<CsvRow> rows = CsvLoader.load(new File(path));

        // 2. The same engines as in the window (each one inside the fail-safe layer).
        ThreatEngine urlEngine = new FailSafeEngine(new UrlRuleEngine(), InputType.URL);
        ThreatEngine messageEngine =
                new FailSafeEngine(new MessageRuleEngine(), InputType.MESSAGE);
        BatchScanService service = new BatchScanService(urlEngine, messageEngine);

        // 3. Check every row, one after the other.
        List<ScanResult> results = service.scanAll(rows, null);

        // 4. Compare with the expected result.
        int checked = 0;
        int passed = 0;

        for (int i = 0; i < rows.size(); i++) {
            CsvRow row = rows.get(i);
            ScanResult result = results.get(i);
            String actual = result.getRiskLevel().getLabel();

            if (row.getExpected() == null) {
                System.out.println("SKIP  row " + row.getId()
                        + " (the file gives no expected level) actual=" + actual);
                continue;
            }

            checked++;
            String expected = row.getExpected().getLabel();

            if (row.getExpected() == result.getRiskLevel()) {
                passed++;
                System.out.println("OK    row " + row.getId()
                        + "  expected=" + expected + "  actual=" + actual);
            } else {
                System.out.println("WRONG row " + row.getId()
                        + "  expected=" + expected + "  actual=" + actual);
            }
            System.out.println("      " + result.getReasonsText());
        }

        System.out.println();
        System.out.println(passed + "/" + checked + " passed");
    }
}
