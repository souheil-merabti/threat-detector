package engine;

import message.MessageRuleEngine;
import model.InputType;
import model.RiskLevel;
import model.ScanResult;


public class FailSafeEngineTest {

    private static int passed = 0;
    private static int total = 0;

    public static void main(String[] args) {

     
        ThreatEngine url = new FailSafeEngine(new UrlRuleEngine(), InputType.URL);
        ThreatEngine msg = new FailSafeEngine(new MessageRuleEngine(), InputType.MESSAGE);

        check("Normal URL stays Low",
                url.analyze("https://www.example.edu/courses/cs302"), RiskLevel.LOW);
        check("Risky URL stays High",
                url.analyze("http://192.168.1.50/portal/update"), RiskLevel.HIGH);
        check("Normal message stays Low",
                msg.analyze("Your lab appointment is confirmed."), RiskLevel.LOW);
        check("Risky message stays High",
                msg.analyze("URGENT! Verify your account password immediately. http://fake-bank.com"),
                RiskLevel.HIGH);

    
        check("URL null", url.analyze(null), RiskLevel.NOT_VERIFIED);
        check("URL empty", url.analyze(""), RiskLevel.NOT_VERIFIED);
        check("URL blank", url.analyze("   "), RiskLevel.NOT_VERIFIED);
        check("URL malformed", url.analyze("ht!tp://invalid_url_format.com/test"),
                RiskLevel.NOT_VERIFIED);
        check("Message null", msg.analyze(null), RiskLevel.NOT_VERIFIED);
        check("Message empty", msg.analyze(""), RiskLevel.NOT_VERIFIED);

   
        ThreatEngine throwing = new FailSafeEngine(
                in -> { throw new IllegalStateException("boom"); }, InputType.URL);
        check("Engine throws an exception", throwing.analyze("http://a.com"),
                RiskLevel.NOT_VERIFIED);

        ThreatEngine nullResult = new FailSafeEngine(in -> null, InputType.URL);
        check("Engine returns null", nullResult.analyze("http://a.com"),
                RiskLevel.NOT_VERIFIED);

        ThreatEngine missing = new FailSafeEngine(null, InputType.URL);
        check("Engine is null", missing.analyze("http://a.com"),
                RiskLevel.NOT_VERIFIED);

       
        ThreatEngine slow = new FailSafeEngine(in -> {
            try {
                Thread.sleep(3000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return ScanResult.notVerified(in, InputType.URL, "never reached");
        }, InputType.URL, 300);

        long start = System.currentTimeMillis();
        ScanResult timedOut = slow.analyze("http://slow.example.com");
        long elapsed = System.currentTimeMillis() - start;

        check("Timeout gives Not Verified", timedOut, RiskLevel.NOT_VERIFIED);
        total++;
        if (elapsed < 1500) {
            passed++;
            System.out.println("OK    Timeout returned quickly (" + elapsed + " ms)");
        } else {
            System.out.println("WRONG Timeout took too long (" + elapsed + " ms)");
        }

        System.out.println();
        System.out.println(passed + "/" + total + " passed");
    }

    private static void check(String name, ScanResult result, RiskLevel expected) {
        total++;
        if (result != null && result.getRiskLevel() == expected) {
            passed++;
            System.out.println("OK    " + name + " -> " + result.getReasonsText());
        } else {
            System.out.println("WRONG " + name + " -> " + result);
        }
    }
}
