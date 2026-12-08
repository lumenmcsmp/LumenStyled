package dev.lumenmc.styled;

/** The pure part of nickname checking: shape, length, colors. Uniqueness needs the server and lives in Nicks. */
public final class NickRules {
    private NickRules() {}

    /** An error: the lang key and the number it needs (or -1). */
    public record Error(String key, int arg) {}

    /**
     * Characters that would let a nickname be invisible or look like somebody else's: controls, format characters (zero width, right to
     * left overrides), private use, unassigned, lone surrogates and every space except the plain one.
     */
    static boolean allowed(char c) {
        if (c == ' ') return true;
        if (Character.isWhitespace(c) || Character.isSpaceChar(c)) return false;
        return switch (Character.getType(c)) {
            case Character.CONTROL, Character.FORMAT, Character.PRIVATE_USE, Character.UNASSIGNED, Character.LINE_SEPARATOR,
                 Character.PARAGRAPH_SEPARATOR -> false;
            default -> true;
        };
    }

    /** The form used to compare names: no codes' leftovers, compatibility-folded, no spaces, lower case. "N o t c h" equals "notch". */
    public static String normalize(String visible) {
        String n = java.text.Normalizer.normalize(visible, java.text.Normalizer.Form.NFKC);
        StringBuilder out = new StringBuilder();
        n.codePoints().forEach(cp -> {
            if (!Character.isWhitespace(cp) && Character.getType(cp) != Character.FORMAT) out.appendCodePoint(cp);
        });
        return out.toString().toLowerCase(java.util.Locale.ROOT);
    }

    /** Returns null when the nickname is fine. */
    public static Error check(String raw, int min, int max, boolean colorsAllowed) {
        if (raw == null) return new Error("lumenstyled.nick.invalid", -1);
        String t = raw.trim();
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (c == '§' || c == '{' || c == '}' || !allowed(c)) return new Error("lumenstyled.nick.invalid", -1);
        }
        if (!colorsAllowed && Text.hasCodes(t)) return new Error("lumenstyled.nick.no_colors", -1);
        String visible = Text.strip(t).trim();
        int len = visible.codePointCount(0, visible.length());
        if (len < min) return new Error("lumenstyled.nick.too_short", min);
        if (len > max) return new Error("lumenstyled.nick.too_long", max);
        return null;
    }
}
