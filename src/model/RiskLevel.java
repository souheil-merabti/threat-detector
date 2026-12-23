package model;


public enum RiskLevel {

    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High"),
    NOT_VERIFIED("Not Verified");

  
    private final String label;

    RiskLevel(String label) {
        this.label = label;
    }

  
    public String getLabel() {
        return label;
    }

    
    @Override
    public String toString() {
        return label;
    }

    public static RiskLevel fromLabel(String text) {
        if (text == null) {
            return NOT_VERIFIED;
        }

        String cleaned = text.trim();

        if (cleaned.equalsIgnoreCase("Failed")
                || cleaned.equalsIgnoreCase("Unknown")
                || cleaned.equalsIgnoreCase("Error")) {
            return NOT_VERIFIED;
        }

        for (RiskLevel level : values()) {
            if (level.label.equalsIgnoreCase(cleaned)) {
                return level;
            }
        }

        return NOT_VERIFIED;
    }
}
