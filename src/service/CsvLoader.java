package service;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import model.CsvRow;
import model.InputType;
import model.RiskLevel;

/**
 * Reads a CSV file and turns every line into a CsvRow.
 *
 * This class contains no GUI code, so it can be tested alone.
 * The expected columns are:
 *
 *   id , input_type , content , expected_risk_level , ...
 *
 * Extra columns are ignored.
 *
 * The parser understands quoted fields, so a content like
 *   "Hello, please click here"
 * does not break the line. It also removes the byte order mark (BOM)
 * that some editors add at the start of a file.
 */
public final class CsvLoader {

    private CsvLoader() {
        // Utility class: nobody needs to create an object of it.
    }

    /**
     * Reads the file and returns the list of rows.
     * Blank lines are skipped.
     *
     * Throws IOException with a clear message when the file
     * cannot be read, so the GUI can show it to the user.
     */
    public static List<CsvRow> load(File file) throws IOException {
        if (file == null) {
            throw new IOException("No file was chosen.");
        }
        if (!file.exists()) {
            throw new IOException("The file does not exist: " + file.getAbsolutePath());
        }
        if (!file.isFile()) {
            throw new IOException("This is not a file: " + file.getAbsolutePath());
        }

        List<String> lines = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
        List<CsvRow> rows = new ArrayList<>();

        if (lines.isEmpty()) {
            return rows;
        }

        // Remove the BOM from the first line when it is present.
        String firstLine = removeBom(lines.get(0));

        int start = 0;
        if (isHeader(firstLine)) {
            start = 1; // skip the header line
        }

        for (int i = start; i < lines.size(); i++) {
            String line = removeBom(lines.get(i));

            if (line.trim().isEmpty()) {
                continue; // skip empty lines
            }

            rows.add(parseRow(line, i + 1));
        }

        return rows;
    }

    /**
     * Turns one line into a CsvRow.
     *
     * lineNumber is used only to explain errors, for example
     * "Line 7: unknown input type".
     */
    private static CsvRow parseRow(String line, int lineNumber) {
        List<String> fields = parseLine(line);

        // A correct line needs at least 4 columns.
        if (fields.size() < 4) {
            return new CsvRow(first(fields, 0), null, first(fields, 2), null,
                    "Line " + lineNumber + " has only " + fields.size()
                            + " columns; at least 4 are needed");
        }

        String id = first(fields, 0);
        String rawType = first(fields, 1);
        String content = first(fields, 2);
        String expectedText = first(fields, 3);

        // The expected level can be empty: that is allowed, not an error.
        RiskLevel expected = expectedText.isEmpty()
                ? null
                : RiskLevel.fromLabel(expectedText);

        // The type must be known.
        InputType type = InputType.fromText(rawType);
        if (type == null) {
            return new CsvRow(id, null, content, expected,
                    "Line " + lineNumber + ": unknown input type \"" + rawType + "\"");
        }

        // An empty content cannot be checked.
        if (content.isEmpty()) {
            return new CsvRow(id, type, content, expected,
                    "Line " + lineNumber + ": the content is empty");
        }

        // Everything is fine.
        return new CsvRow(id, type, content, expected, null);
    }

    /**
     * Splits one CSV line into fields.
     *
     * Rules used:
     *  - a comma separates two fields
     *  - text between double quotes is one field, even with commas inside
     *  - two double quotes inside a quoted field mean one real quote
     *
     * Example:  7,"Hello, world",URL
     * gives:    [7, Hello, world, URL]
     */
    public static List<String> parseLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);

            if (inQuotes) {
                if (c == '"') {
                    // "" inside quotes -> one real quote character
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(c);
                }
            } else {
                if (c == '"') {
                    inQuotes = true;
                } else if (c == ',') {
                    fields.add(current.toString().trim());
                    current.setLength(0);
                } else {
                    current.append(c);
                }
            }
        }

        fields.add(current.toString().trim());
        return fields;
    }

    /**
     * True when the first line looks like a title line
     * (for example "id,input_type,content,expected_risk_level,...").
     */
    private static boolean isHeader(String line) {
        String lower = line.toLowerCase();
        return lower.startsWith("id,")
                || lower.startsWith("\"id\",")
                || lower.contains("input_type")
                || lower.contains("expected_risk");
    }

    /** Removes the invisible BOM character at the start of a text. */
    private static String removeBom(String text) {
        if (text != null && !text.isEmpty() && text.charAt(0) == '\uFEFF') {
            return text.substring(1);
        }
        return text;
    }

    /** Returns a field or an empty string when the column is missing. */
    private static String first(List<String> fields, int index) {
        if (index < fields.size() && fields.get(index) != null) {
            return fields.get(index);
        }
        return "";
    }
}
