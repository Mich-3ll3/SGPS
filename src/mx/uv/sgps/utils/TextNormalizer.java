package mx.uv.sgps.utils;

/**
 *
 * @author m1ch3
 */

public class TextNormalizer {
    
    private static final String WHITESPACE_PATTERN = "[\\s\\u00A0]+";

    private TextNormalizer() {
        
    }

    public static String normalize(String text) {
        String normalizedText = "";

        if (text != null) {
            normalizedText = text.replaceAll(WHITESPACE_PATTERN, " ").trim();
        }

        return normalizedText;
    }
}
