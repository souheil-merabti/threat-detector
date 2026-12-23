package model;

/**
 * One line of a CSV file, already checked by the CsvLoader.
 *
 * The CSV file has these columns:
 *   id , input_type , content , expected_risk_level , ...
 *
 * If something is wrong with the line, "problem" holds a short message.
 * A row with a problem is still shown in the table, but it is reported
 * as "Not Verified" (never as safe).
 */
public final class CsvRow {

    private final String id;          // first column
    private final InputType type;     // URL or MESSAGE, or null when unknown
    private final String content;     // the URL or the message to check
    private final RiskLevel expected; // the risk written in the file, or null
    private final String problem;     // null when the row is fine

    public CsvRow(String id, InputType type, String content,
                  RiskLevel expected, String problem) {
        this.id = (id == null) ? "" : id;
        this.type = type;
        this.content = (content == null) ? "" : content;
        this.expected = expected;
        this.problem = problem;
    }

    public String getId() {
        return id;
    }

    public InputType getType() {
        return type;
    }

    public String getContent() {
        return content;
    }

    /**
     * The risk level written in the CSV file.
     * Can be null when the file does not give an expected level.
     */
    public RiskLevel getExpected() {
        return expected;
    }

    /**
     * A short description of what is wrong with the line,
     * or null when the line is correct.
     */
    public String getProblem() {
        return problem;
    }

    public boolean hasProblem() {
        return problem != null;
    }

    /**
     * The type we use for scanning. When the file has an unknown type,
     * we fall back to URL only to have a value; the row is still
     * reported as Not Verified because of its problem message.
     */
    public InputType getTypeOrUrl() {
        return (type == null) ? InputType.URL : type;
    }
}
