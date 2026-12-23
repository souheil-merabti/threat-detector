package service;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;

import model.CsvRow;
import model.InputType;
import model.RiskLevel;

/**
 * Test for the CSV reader.
 *
 * It creates its own small CSV file in the temporary folder,
 * so it does not need the project CSV file.
 */
public class CsvLoaderTest {

    public static void main(String[] args) throws IOException {

        // --- 1. Splitting a line with quotes and commas ---
        List<String> fields = CsvLoader.parseLine("7,\"Hello, world\",\"A \"\"quoted\"\" word\",Low");
        expect("Quoted comma stays in one field", fields.size(), 4);
        expect("Content is correct", "Hello, world", fields.get(1));
        expect("Quotes are unescaped", "A \"quoted\" word", fields.get(2));

        // --- 2. Build a temporary CSV file ---
        File file = Files.createTempFile("csv_loader_test_", ".csv").toFile();

        String content = ""
                + "id,input_type,content,expected_risk_level,extra\n"
                + "1,URL,https://www.example.edu,Low,ok\n"
                + "2,MESSAGE,\"URGENT! Verify your password\",High,ok\n"
                + "3,URL,,Not Verified,empty content\n"
                + "4,VIDEO,https://example.com,Low,bad type\n"
                + "5,URL\n"
                + "\n"
                + "6,URL,http://192.168.1.50/x,High,last row\n";

        Files.write(file.toPath(), Arrays.asList(content.split("\n")),
                StandardCharsets.UTF_8);

        try {
            List<CsvRow> rows = CsvLoader.load(file);

            // The header line and the empty line are skipped: 6 data lines.
            expect("Six rows were read", rows.size(), 6);

            CsvRow first = rows.get(0);
            expect("First id", "1", first.getId());
            expect("First type", InputType.URL, first.getType());
            expect("First expected risk", RiskLevel.LOW, first.getExpected());
            expect("First row has no problem", false, first.hasProblem());

            CsvRow second = rows.get(1);
            expect("Quoted comma read correctly",
                    "URGENT! Verify your password", second.getContent());
            expect("Second type", InputType.MESSAGE, second.getType());

            expect("Empty content is reported", true, rows.get(2).hasProblem());
            expect("Unknown type is reported", true, rows.get(3).hasProblem());
            expect("Short row is reported", true, rows.get(4).hasProblem());

            CsvRow last = rows.get(5);
            expect("Last row was read", "6", last.getId());
            expect("Last row has no problem", false, last.hasProblem());

            // --- 3. A missing file gives a clear IOException ---
            boolean threw = false;
            try {
                CsvLoader.load(new File(file.getParentFile(), "no_such_file_123.csv"));
            } catch (IOException e) {
                threw = true;
                System.out.println("OK    Missing file -> " + e.getMessage());
            }
            expect("Missing file throws IOException", true, threw);

        } finally {
            // Delete the temporary file.
            Files.deleteIfExists(file.toPath());
        }

        // --- 4. The quirks of the official file ---
        // The header ends with ",," and row 1 has commas that are NOT in quotes,
        // so that row has more columns than the header. It must still be read well.
        File official = Files.createTempFile("csv_official_like_", ".csv").toFile();
        try {
            Files.write(official.toPath(), Arrays.asList(
                    "id,input_type,content,expected_risk_level,expected_category,"
                            + "triggered_rules_description,,",
                    "1,URL,https://www.example.edu/courses/cs302,Low,Legitimate HTTPs URL,"
                            + "Valid HTTPs protocol, standard domain layout, clean URL path.",
                    "2,URL,http://192.168.1.50/portal/update,High,Suspicious URL,"
                            + "Uses unencrypted HTTP; Hostname is a raw IP address.,,",
                    "10,MESSAGE,,Not Verified,Empty Input Error,Empty input string.,,"),
                    StandardCharsets.UTF_8);

            List<CsvRow> rows = CsvLoader.load(official);
            expect("Official-like file: 3 rows", rows.size(), 3);
            expect("Row with extra commas: type", InputType.URL, rows.get(0).getType());
            expect("Row with extra commas: expected", RiskLevel.LOW, rows.get(0).getExpected());
            expect("Row with extra commas: no problem", false, rows.get(0).hasProblem());
            expect("Row 2 expected", RiskLevel.HIGH, rows.get(1).getExpected());
            expect("Empty content row is reported", true, rows.get(2).hasProblem());
            expect("Empty content row expects Not Verified",
                    RiskLevel.NOT_VERIFIED, rows.get(2).getExpected());
        } finally {
            Files.deleteIfExists(official.toPath());
        }
    }

    private static void expect(String name, Object expected, Object actual) {
        if (expected.equals(actual)) {
            System.out.println("OK    " + name + " -> " + actual);
        } else {
            System.out.println("WRONG " + name + " -> expected="
                    + expected + " actual=" + actual);
        }
    }
}
