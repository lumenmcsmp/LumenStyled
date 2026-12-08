package dev.lumenmc.styled;

/** The pure part of nickname checking: shape, length, colors. Uniqueness needs the server and lives in Nicks. */
public final class NickRules {
    private NickRules() {}

    /** An error: the lang key and the number it needs (or -1). */
    public record Error(String key, int arg) {}

    /** Returns null when the nickname is fine. */
    public static Error check(String raw, int min, int max, boolean colorsAllowed) {
        if (raw == null) return new Error("lumenstyled.nick.invalid", -1);
        String t = raw.trim();
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (Character.isISOControl(c) || c == '§' || c == '{' || c == '}') return new Error("lumenstyled.nick.invalid", -1);
        }
        if (!colorsAllowed && Text.hasCodes(t)) return new Error("lumenstyled.nick.no_colors", -1);
        String visible = Text.strip(t).trim();
        int len = visible.codePointCount(0, visible.length());
        if (len < min) return new Error("lumenstyled.nick.too_short", min);
        if (len > max) return new Error("lumenstyled.nick.too_long", max);
        return null;
    }
}
