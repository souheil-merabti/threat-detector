package model;


public enum InputType {

    URL("URL"),
    MESSAGE("Message");

    // The text we show to the user
    private final String label;

    InputType(String label) {
        this.label = label;
    }

  
    public String getLabel() {
        return label;
    }

  
    @Override
    public String toString() {
        return label;
    }

  
    public static InputType fromText(String text) {
        if (text == null) {
            return null;
        }

        String cleaned = text.trim(); //remove die Entfernnung

        if (cleaned.equalsIgnoreCase("URL") || cleaned.equalsIgnoreCase("LINK")) {
            return URL;
        }
        if (cleaned.equalsIgnoreCase("MESSAGE")
                || cleaned.equalsIgnoreCase("SMS")
                || cleaned.equalsIgnoreCase("EMAIL")
                || cleaned.equalsIgnoreCase("TEXT")) {
            return MESSAGE;
        }
        return null;
    }
}
