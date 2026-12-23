package model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;


public final class ScanResult {

    private final String input;
    private final InputType type;
    private final RiskLevel riskLevel;
    private final List<String> reasons;

  
    public ScanResult(String input, InputType type, RiskLevel riskLevel, List<String> reasons) {
        this.input = (input == null) ? "" : input;
        this.type = type;
        this.riskLevel = (riskLevel == null) ? RiskLevel.NOT_VERIFIED : riskLevel;


        List<String> copy = new ArrayList<>();
        if (reasons != null) {
            copy.addAll(reasons);
        }
        this.reasons = Collections.unmodifiableList(copy);
    }

 
    public static ScanResult notVerified(String input, InputType type, String reason) {
        List<String> reasons = new ArrayList<>();
        reasons.add(reason);
        return new ScanResult(input, type, RiskLevel.NOT_VERIFIED, reasons);
    }

    public InputType getType() {
        return type;
    }

    public RiskLevel getRiskLevel() {
        return riskLevel;
    }

    public List<String> getReasons() {
        return reasons;
    }

  
    public String getReasonsText() {
        return String.join("; ", reasons);
    }

    @Override
    public String toString() {
        return riskLevel + " | " + type + " | " + input + " | " + getReasonsText();
    }
}
