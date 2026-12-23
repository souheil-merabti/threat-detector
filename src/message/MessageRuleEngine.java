package message;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import engine.ThreatEngine;
import model.InputType;
import model.RiskLevel;
import model.ScanResult;

/**
 * Option A of the project: local rule-based detection for messages.
 *
 * The engine searches for these signs. Every sign adds points:
 *
 *   Urgency words (urgent, immediately, suspended...) ... +2 each
 *   Credential words (password, verify your account...) . +3 each
 *   Fraud words (winner, prize, lottery...) ............. +3 each
 *   Money words (send money, bitcoin, gift card...) ..... +3 each
 *   Short deadline (24 hours, 48 hours...) .............. +3 each
 *   Account threat (suspension, account locked...) ...... +2 each
 *   A link that uses a raw IP address ................... +3
 *   Normal notification words (account, review...) ...... +2, counted ONCE
 *   A link inside the message ........................... +2
 *
 * Points are added. Then:
 *   score 0 - 1  -> Low
 *   score 2 - 5  -> Medium
 *   score 6 +    -> High
 *
 * An empty message is "Not Verified", never "Low".
 */
public class MessageRuleEngine implements ThreatEngine {

    // Words that push the reader to act fast.
    private static final String[] URGENCY_WORDS = {
        "urgent", "immediately", "act now", "asap",
        "expire", "limited time", "suspended",
        "urgence", "immediatement"
    };

    // Words that ask for private information.
    private static final String[] CREDENTIAL_WORDS = {
        "password", "verify your account", "login",
        "credentials", "bank account", "pin code",
        "mot de passe", "confirmer votre compte", "identifiant"
    };

    // Words used by fake prizes and lotteries.
    private static final String[] FRAUD_WORDS = {
        "won", "winner", "prize", "lottery",
        "claim your reward", "free gift",
        "you have been selected",
        "gagne", "felicitations", "prix",
        "recompense", "cadeau gratuit"
    };

    // Words that ask for money.
    private static final String[] MONEY_WORDS = {
        "transfer money", "send money", "payment required",
        "bitcoin", "gift card", "wire transfer",
        "transfert d'argent", "envoyer de l'argent"
    };

    // A short deadline is a typical pressure trick.
    private static final String[] TIME_WORDS = {
        "24 hours", "48 hours", "72 hours", "24 heures", "48 heures"
    };

    // Threats about the account of the reader.
    private static final String[] THREAT_WORDS = {
        "suspension", "verification required", "account locked", "will be closed"
    };

    // Words of a normal notification. They are not dangerous, but a message
    // that only talks about "your account" is not 100% neutral either.
    private static final String[] MILD_WORDS = {
        "account", "notification", "review", "statement", "settings"
    };

    // Finds links such as http://..., https://... or www....
    private static final Pattern URL_PATTERN =
            Pattern.compile("(https?://|www\\.)\\S+", Pattern.CASE_INSENSITIVE);

    // Finds a link whose address is four numbers, for example http://192.168.1.50/x
    private static final Pattern IP_LINK_PATTERN =
            Pattern.compile("https?://\\d{1,3}(\\.\\d{1,3}){3}");

    @Override
    public ScanResult analyze(String input) {
        return scan(input);
    }

    /**
     * Does the real work. It is public so the tests can call it directly.
     */
    public ScanResult scan(String message) {

        // 1. Empty input cannot be checked.
        if (message == null || message.trim().isEmpty()) {
            return ScanResult.notVerified(message, InputType.MESSAGE,
                    "Empty or null message");
        }

        String text = message.toLowerCase(Locale.ROOT);

        List<String> reasons = new ArrayList<>();
        int score = 0;

        // --- Urgency ----------------------------------------------------
        for (String word : URGENCY_WORDS) {
            if (containsWord(text, word)) {
                score += 2;
                reasons.add("Urgency sign found: \"" + word + "\"");
            }
        }

        // --- Credential request -----------------------------------------
        for (String word : CREDENTIAL_WORDS) {
            if (containsWord(text, word)) {
                score += 3;
                reasons.add("Request for private information: \"" + word + "\"");
            }
        }

        // --- Fraud / prize ----------------------------------------------
        for (String word : FRAUD_WORDS) {
            if (containsWord(text, word)) {
                score += 3;
                reasons.add("Prize or fraud sign found: \"" + word + "\"");
            }
        }

        // --- Money request ----------------------------------------------
        for (String word : MONEY_WORDS) {
            if (containsWord(text, word)) {
                score += 3;
                reasons.add("Suspicious money request: \"" + word + "\"");
            }
        }

        // --- Short deadline ----------------------------------------------
        for (String word : TIME_WORDS) {
            if (containsWord(text, word)) {
                score += 3;
                reasons.add("Short deadline found: \"" + word + "\"");
            }
        }

        // --- Threat about the account ------------------------------------
        for (String word : THREAT_WORDS) {
            if (containsWord(text, word)) {
                score += 2;
                reasons.add("Account threat found: \"" + word + "\"");
            }
        }

        // --- A link that uses a raw IP address ----------------------------
        if (IP_LINK_PATTERN.matcher(text).find()) {
            score += 3;
            reasons.add("The link uses a raw IP address");
        }

        // --- Normal notification words (counted only once) ----------------
        for (String word : MILD_WORDS) {
            if (containsWord(text, word)) {
                score += 2;
                reasons.add("General notification wording: \"" + word + "\"");
                break; // one match is enough
            }
        }

        // --- A link inside the message -----------------------------------
        if (URL_PATTERN.matcher(text).find()) {
            score += 2;
            reasons.add("A link is included in the message");
        }

        // --- From points to risk level -----------------------------------
        RiskLevel riskLevel;
        if (score >= 6) {
            riskLevel = RiskLevel.HIGH;
        } else if (score >= 2) {
            riskLevel = RiskLevel.MEDIUM;
        } else {
            riskLevel = RiskLevel.LOW;
            reasons.add("No major suspicious sign found");
        }

        return new ScanResult(message, InputType.MESSAGE, riskLevel, reasons);
    }

    /**
     * True when the text contains the word as a real, separate word.
     *
     * A simple contains() is not enough: "won" is also found inside
     * "wonder" and "won't", which would give a false alarm. Here the
     * character before and after the word must not be a letter or an
     * apostrophe.
     */
    private boolean containsWord(String text, String word) {
        int index = text.indexOf(word);

        while (index >= 0) {
            int before = index - 1;
            int after = index + word.length();

            boolean startIsFree = before < 0
                    || !isLetterOrApostrophe(text.charAt(before));
            boolean endIsFree = after >= text.length()
                    || !isLetterOrApostrophe(text.charAt(after));

            if (startIsFree && endIsFree) {
                return true;
            }

            index = text.indexOf(word, index + 1);
        }

        return false;
    }

    /** Letters and apostrophes belong to a word, so they block a match. */
    private boolean isLetterOrApostrophe(char c) {
        return Character.isLetter(c) || c == '\'' || c == '\u2019';
    }
}
