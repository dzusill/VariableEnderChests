package me.saif.betterenderchests.share;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Turns the lang file strings (already colour-translated to '§' codes, hex as §x§r§r§g§g§b§b) into Adventure
 * components, which carry the hover and click parts. Paper only.
 */
public final class ShareText {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
            .character(LegacyComponentSerializer.SECTION_CHAR)
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();

    private ShareText() {
    }

    public static Component legacy(String text) {
        return LEGACY.deserialize(text == null ? "" : text);
    }

    public static String toLegacy(Component component) {
        return LEGACY.serialize(component);
    }

    /**
     * Item names and lore: not italic unless the text asks for it.
     */
    public static Component itemText(String text) {
        return legacy(text).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    /**
     * Joins lines into one component with line breaks (hover texts).
     */
    public static Component lines(List<String> lines) {
        Component result = Component.empty();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0)
                result = result.append(Component.newline());
            result = result.append(legacy(lines.get(i)));
        }
        return result;
    }

    /**
     * One message line where {@code placeholder} is swapped for a component (the clickable button).
     */
    public static Component withComponent(String line, String placeholder, Component replacement) {
        if (!line.contains(placeholder))
            return legacy(line);
        Component result = Component.empty();
        String[] parts = line.split(Pattern.quote(placeholder), -1);
        // colours set before the placeholder carry over into the text after it
        String carry = "";
        for (int i = 0; i < parts.length; i++) {
            if (i > 0)
                result = result.append(replacement);
            String part = carry + parts[i];
            if (!part.isEmpty())
                result = result.append(legacy(part));
            carry = lastColours(carry + parts[i]);
        }
        return result;
    }

    public static Component clickable(Component text, Component hover, String command) {
        return text.hoverEvent(HoverEvent.showText(hover)).clickEvent(ClickEvent.runCommand(command));
    }

    /**
     * Case-insensitive match of any token, so [EC] and [Ec] work too.
     */
    public static Pattern tokenPattern(List<String> tokens) {
        String alternation = tokens.stream()
                .sorted((a, b) -> Integer.compare(b.length(), a.length()))
                .map(Pattern::quote)
                .collect(Collectors.joining("|"));
        return Pattern.compile(alternation, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    }

    public static boolean containsToken(String plain, List<String> tokens) {
        if (plain == null || tokens.isEmpty())
            return false;
        String lower = plain.toLowerCase(Locale.ROOT);
        for (String token : tokens) {
            if (lower.contains(token.toLowerCase(Locale.ROOT)))
                return true;
        }
        return false;
    }

    public static Component replaceTokens(Component message, Pattern pattern, int times, Component replacement) {
        TextReplacementConfig config = TextReplacementConfig.builder()
                .match(pattern)
                .replacement(replacement)
                .times(times)
                .build();
        return message.replaceText(config);
    }

    /**
     * The colour and format codes still active at the end of a legacy string, so they can be applied again after
     * an inserted component.
     */
    static String lastColours(String text) {
        StringBuilder active = new StringBuilder();
        for (int i = 0; i < text.length() - 1; i++) {
            if (text.charAt(i) != LegacyComponentSerializer.SECTION_CHAR)
                continue;
            char code = Character.toLowerCase(text.charAt(i + 1));
            if (code == 'x' && i + 13 < text.length()) {
                active.setLength(0);
                active.append(text, i, i + 14);
                i += 13;
            } else if ("0123456789abcdef".indexOf(code) >= 0 || code == 'r') {
                active.setLength(0);
                if (code != 'r')
                    active.append(LegacyComponentSerializer.SECTION_CHAR).append(code);
                i++;
            } else if ("klmno".indexOf(code) >= 0) {
                active.append(LegacyComponentSerializer.SECTION_CHAR).append(code);
                i++;
            }
        }
        return active.toString();
    }
}
