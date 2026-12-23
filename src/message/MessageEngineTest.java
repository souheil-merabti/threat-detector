package message;

import model.ScanResult;

/**
 * Small test for the message rules.
 *
 * Run As > Java Application. Every case must print OK.
 */
public class MessageEngineTest {

    public static void main(String[] args) {

        MessageRuleEngine engine = new MessageRuleEngine();

        check(engine, "Normal message",
                "Hello, how are you today?", "Low");

        check(engine, "Suspicious message",
                "URGENT! Verify your account password immediately. http://fake-bank.com",
                "High");

        check(engine, "Lab appointment (no sign)",
                "Your lab appointment is confirmed for tomorrow at 2:00 PM. Reply 1 to confirm.",
                "Low");

        // Row 7 of the official dataset: the expected result is High.
        check(engine, "Account threat + deadline + IP link (dataset row 7)",
                "Notice: Account verification required within 24 hours. "
                        + "Visit http://192.168.1.50/verify to prevent suspension.",
                "High");

        // Row 8 of the official dataset: the expected result is Medium.
        check(engine, "General notification (dataset row 8)",
                "Please review your weekly account digest and notification settings.",
                "Medium");

        check(engine, "Empty message", "", "Not Verified");
        check(engine, "Null message", null, "Not Verified");
    }

    /** Checks one message and prints the result. */
    private static void check(MessageRuleEngine engine, String name,
                              String text, String expected) {
        ScanResult result = engine.scan(text);
        String actual = result.getRiskLevel().getLabel();

        if (actual.equals(expected)) {
            System.out.println("OK    " + name + " -> " + actual);
        } else {
            System.out.println("WRONG " + name + " -> expected=" + expected
                    + " actual=" + actual);
        }
        System.out.println("      " + result.getReasonsText());
    }
}
