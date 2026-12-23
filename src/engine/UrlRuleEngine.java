package engine;

import java.util.ArrayList;
import java.util.List;

import model.InputType;
import model.RiskLevel;
import model.ScanResult;


public class UrlRuleEngine implements ThreatEngine {

 
    private static final String[] SENSITIVE_WORDS = {
        "login", "signin", "verify", "account", "secure",
        "update", "password", "confirm"
    };

    @Override
    public ScanResult analyze(String input) {

        // 1. Empty input cannot be checked.
        if (input == null || input.trim().isEmpty()) {
            return ScanResult.notVerified(input, InputType.URL, "Empty input");
        }

        String url = input.trim();
        String lower = url.toLowerCase();

        boolean isHttp = lower.startsWith("http://");
        boolean isHttps = lower.startsWith("https://");

        // 2. A URL must start with http:// or https:// .
        if (!isHttp && !isHttps) {
            return ScanResult.notVerified(url, InputType.URL,
                    "Malformed URL: it must start with http:// or https://");
        }

        // 3. A real URL never contains a space.
        if (containsWhitespace(url)) {
            return ScanResult.notVerified(url, InputType.URL,
                    "Malformed URL: it contains spaces");
        }

        // 4. Keep only the part after "://" and before the first "/".
        String afterScheme = lower.substring(lower.indexOf("://") + 3);
        String address = afterScheme;
        if (afterScheme.contains("/")) {
            address = afterScheme.substring(0, afterScheme.indexOf("/"));
        }

        // 5. "user:token@site.com" -> the real host is after the "@".
        boolean hasAt = address.contains("@");
        String host = address;
        if (hasAt) {
            host = address.substring(address.lastIndexOf("@") + 1);
        }

        // 6. Remove the port, for example ":8080".
        if (host.contains(":")) {
            host = host.substring(0, host.indexOf(":"));
        }

        // 7. No host means the URL is not usable.
        if (host.isEmpty()) {
            return ScanResult.notVerified(url, InputType.URL,
                    "Malformed URL: there is no website name");
        }

        int score = 0;
        List<String> reasons = new ArrayList<>();

        // --- Rule 1: no encryption -------------------------------------
        if (isHttp) {
            score += 2;
            reasons.add("Uses unencrypted HTTP");
        }

        // --- Rule 2: raw IP address instead of a domain ----------------
        boolean isIp = isIpAddress(host);
        if (isIp) {
            score += 3;
            reasons.add("Hostname is a raw IP address instead of a domain name");
        }

        // --- Rule 3: "@" hides the real destination --------------------
        if (hasAt) {
            score += 3;
            reasons.add("Contains @ symbol in the address part of the URL");
        }

        // --- Rule 4: too many subdomains -------------------------------
        // Example: brand.account-security.example-portal.net
        if (!isIp) {
            int dots = host.length() - host.replace(".", "").length();
            int subdomains = dots - 1;
            if (host.startsWith("www.")) {
                subdomains = subdomains - 1;
            }
            if (subdomains > 1) {
                score += 2;
                reasons.add("Multiple nested subdomains and a misleading domain structure");
            }
        }

     
        for (String word : SENSITIVE_WORDS) {
            if (lower.contains(word)) {
                score += 1;
                reasons.add("Contains the sensitive keyword \"" + word + "\"");
                break;
            }
        }


        if (reasons.isEmpty()) {
            reasons.add("HTTPS with a standard domain layout; no suspicious sign found");
        }

    
        RiskLevel level;
        if (score >= 4) {
            level = RiskLevel.HIGH;
        } else if (score >= 2) {
            level = RiskLevel.MEDIUM;
        } else {
            level = RiskLevel.LOW;
        }

        return new ScanResult(url, InputType.URL, level, reasons);
    }

    /**
     * True when the text contains a space, a tab or a line break.
     */
    private boolean containsWhitespace(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (Character.isWhitespace(text.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    /**
     * True when the host looks like 192.168.1.50 .
     *
     * It must have exactly four numbers, and each number
     * must be between 0 and 255.
     */
    private boolean isIpAddress(String host) {
        String[] parts = host.split("\\.");
        if (parts.length != 4) {
            return false;
        }

        for (String part : parts) {
            if (part.isEmpty() || part.length() > 3) {
                return false;
            }
            for (int i = 0; i < part.length(); i++) {
                if (!Character.isDigit(part.charAt(i))) {
                    return false;
                }
            }
            int value = Integer.parseInt(part);
            if (value < 0 || value > 255) {
                return false;
            }
        }
        return true;
    }
}
