package dev.lumenmc.styled;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.function.Function;

/**
 * The text format of every template: legacy '&' codes plus {placeholders}. Deliberately small.
 * <ul>
 *   <li>&0-&9 &a-&f colors, &k obfuscated, &l bold, &m strikethrough, &n underline, &o italic, &r reset</li>
 *   <li>&#rrggbb hex color</li>
 *   <li>&& is a literal ampersand; {{ is not special, a '{' that is not a known placeholder stays as text</li>
 *   <li>A color code resets the formats before it (like the game did), format codes add to the current style</li>
 * </ul>
 */
public final class Text {
    private Text() {}

    /** Renders a template; resolver returns the Component for a placeholder name, or null when the name is unknown. */
    public static MutableComponent render(String template, Function<String, Component> resolver) {
        MutableComponent root = Component.empty();
        StringBuilder buf = new StringBuilder();
        Style style = Style.EMPTY;
        int n = template.length();
        for (int i = 0; i < n; i++) {
            char c = template.charAt(i);
            if (c == '&' && i + 1 < n) {
                char d = template.charAt(i + 1);
                if (d == '&') {
                    buf.append('&');
                    i++;
                    continue;
                }
                if (d == '#' && hex(template, i + 2)) {
                    flush(root, buf, style);
                    style = Style.EMPTY.withColor(Integer.parseInt(template.substring(i + 2, i + 8), 16));
                    i += 7;
                    continue;
                }
                ChatFormatting f = ChatFormatting.getByCode(Character.toLowerCase(d));
                if (f != null && d != '#') {
                    flush(root, buf, style);
                    if (f == ChatFormatting.RESET) style = Style.EMPTY;
                    else if (Character.digit(d, 16) >= 0) style = Style.EMPTY.withColor(f);
                    else style = style.applyFormat(f);
                    i++;
                    continue;
                }
            } else if (c == '{') {
                int end = template.indexOf('}', i + 1);
                if (end > i + 1) {
                    Component value = resolver == null ? null : resolver.apply(template.substring(i + 1, end));
                    if (value != null) {
                        flush(root, buf, style);
                        root.append(Component.empty().withStyle(style).append(value));
                        i = end;
                        continue;
                    }
                }
            }
            buf.append(c);
        }
        flush(root, buf, style);
        return root;
    }

    /** Plain text with the codes removed (placeholders are kept as typed). */
    public static String strip(String s) {
        StringBuilder out = new StringBuilder();
        int n = s.length();
        for (int i = 0; i < n; i++) {
            char c = s.charAt(i);
            if (c == '&' && i + 1 < n) {
                char d = s.charAt(i + 1);
                if (d == '&') {
                    out.append('&');
                    i++;
                    continue;
                }
                if (d == '#' && hex(s, i + 2)) {
                    i += 7;
                    continue;
                }
                if (d != '#' && ChatFormatting.getByCode(Character.toLowerCase(d)) != null) {
                    i++;
                    continue;
                }
            }
            out.append(c);
        }
        return out.toString();
    }

    public static boolean hasCodes(String s) {
        return !strip(s).equals(s.replace("&&", "&"));
    }

    private static boolean hex(String s, int from) {
        if (from + 6 > s.length()) return false;
        for (int k = from; k < from + 6; k++) if (Character.digit(s.charAt(k), 16) < 0) return false;
        return true;
    }

    private static void flush(MutableComponent root, StringBuilder buf, Style style) {
        if (buf.isEmpty()) return;
        root.append(Component.literal(buf.toString()).withStyle(style));
        buf.setLength(0);
    }
}
