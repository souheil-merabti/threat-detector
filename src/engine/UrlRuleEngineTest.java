package engine;

import model.ScanResult;


public class UrlRuleEngineTest {

    public static void main(String[] args) {

        String[] urls = {
            "https://www.example.edu/courses/cs302",
            "http://192.168.1.50/portal/update",
            "http://brand.account-security.example-portal.net/login",
            "http://user:token@secure-portal.net/auth",
            "http://www.example-news-blog.org/articles/guide.html",
            "ht!tp://invalid_url_format.com/test",
            "",
            "   ",
            null,
            "www.google.com"
        };

        String[] expected = {
            "Low", "High", "High", "High", "Medium",
            "Not Verified", "Not Verified", "Not Verified", "Not Verified", "Not Verified"
        };

        UrlRuleEngine engine = new UrlRuleEngine();
        int passed = 0;

        for (int i = 0; i < urls.length; i++) {
            ScanResult result = engine.analyze(urls[i]);
            String actual = result.getRiskLevel().getLabel();

            if (actual.equals(expected[i])) {
                passed++;
                System.out.println("OK    expected=" + expected[i] + "  actual=" + actual);
            } else {
                System.out.println("WRONG expected=" + expected[i] + "  actual=" + actual);
            }
            System.out.println("      " + result.getReasonsText());
        }

        System.out.println();
        System.out.println(passed + "/" + urls.length + " passed");
    }
}
