package me.saif.betterenderchests.share;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class ShareTextTest {

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    private static int countClicks(Component component) {
        AtomicInteger count = new AtomicInteger(component.clickEvent() != null ? 1 : 0);
        for (Component child : component.children())
            count.addAndGet(countClicks(child));
        return count.get();
    }

    private final List<String> tokens = List.of("[ec]", "[enderchest]", "[echest]");
    private final Component button = ShareText.clickable(Component.text("BUTTON"), Component.text("hover"), "/ecshare view abc");

    @Test
    void tokenIsFoundInAnyCase() {
        assertTrue(ShareText.containsToken("look at my [EC] guys", tokens));
        assertTrue(ShareText.containsToken("[EnderChest]", tokens));
        assertFalse(ShareText.containsToken("ec without brackets", tokens));
        assertFalse(ShareText.containsToken(null, tokens));
    }

    @Test
    void tokenIsReplacedByTheClickableButton() {
        Pattern pattern = ShareText.tokenPattern(tokens);
        Component result = ShareText.replaceTokens(Component.text("<Adam> look [Ec] here"), pattern, 1, button);

        assertEquals("<Adam> look BUTTON here", plain(result));
        assertEquals(1, countClicks(result));
    }

    @Test
    void onlyTheAllowedNumberOfTokensIsReplaced() {
        Pattern pattern = ShareText.tokenPattern(tokens);
        Component result = ShareText.replaceTokens(Component.text("[ec] [ec] [enderchest]"), pattern, 1, button);
        assertEquals("BUTTON [ec] [enderchest]", plain(result));

        Component two = ShareText.replaceTokens(Component.text("[ec] [ec] [enderchest]"), pattern, 2, button);
        assertEquals("BUTTON BUTTON [enderchest]", plain(two));
    }

    @Test
    void colonTokenIsMatchedLiterally() {
        Pattern pattern = ShareText.tokenPattern(List.of(":ec:", "[enderchest]"));
        Component result = ShareText.replaceTokens(Component.text("look :EC: here, not ec or :ec"), pattern, 1, button);
        assertEquals("look BUTTON here, not ec or :ec", plain(result));
    }

    @Test
    void tokenInsideAFormattedChatLineIsReplaced() {
        // what EssentialsChat renders: prefix, name and message as separate components
        Component line = Component.text("[Member] ", NamedTextColor.GRAY)
                .append(Component.text("Adam", NamedTextColor.WHITE))
                .append(Component.text(": my [echest]!", NamedTextColor.WHITE));
        Component result = ShareText.replaceTokens(line, ShareText.tokenPattern(tokens), 1, button);
        assertEquals("[Member] Adam: my BUTTON!", plain(result));
        assertEquals(1, countClicks(result));
    }

    @Test
    void regexCharactersInTokensAreLiteral() {
        Pattern pattern = ShareText.tokenPattern(List.of("(ec)", "e.c"));
        assertEquals("BUTTON exc", plain(ShareText.replaceTokens(Component.text("(ec) exc"), pattern, 5, button)));
    }

    @Test
    void buttonPlaceholderBecomesAComponent() {
        Component line = ShareText.withComponent("§dAdam §7shares: <button> §7nice", "<button>", button);
        assertEquals("Adam shares: BUTTON nice", plain(line));
        assertEquals(1, countClicks(line));
        ClickEvent click = findClick(line);
        assertNotNull(click);
        assertEquals("/ecshare view abc", click.value());
    }

    @Test
    void lineWithoutPlaceholderStaysPlainText() {
        Component line = ShareText.withComponent("§7no button here", "<button>", button);
        assertEquals("no button here", plain(line));
        assertEquals(0, countClicks(line));
    }

    @Test
    void coloursCarryOverThePlaceholder() {
        assertEquals("§7", ShareText.lastColours("§dAdam §7shares: "));
        assertEquals("§c§l", ShareText.lastColours("§a§r§c§lbold red"));
        assertEquals("", ShareText.lastColours("§aGreen§r reset"));
        assertEquals("§x§1§2§3§4§5§6", ShareText.lastColours("§x§1§2§3§4§5§6hex"));
    }

    @Test
    void hexColoursFromTheLangFileAreKept() {
        Component component = ShareText.legacy("§x§f§f§0§0§0§0red");
        assertEquals("red", plain(component));
        assertNotNull(component.color());
        assertEquals(0xFF0000, component.color().value());
    }

    @Test
    void itemTextIsNotItalic() {
        Component component = ShareText.itemText("§cClose");
        assertEquals(net.kyori.adventure.text.format.TextDecoration.State.FALSE,
                component.decoration(net.kyori.adventure.text.format.TextDecoration.ITALIC));
    }

    @Test
    void hoverLinesAreJoinedWithLineBreaks() {
        assertEquals("a\nb\nc", plain(ShareText.lines(List.of("a", "b", "c"))));
    }

    private static ClickEvent findClick(Component component) {
        if (component.clickEvent() != null)
            return component.clickEvent();
        for (Component child : component.children()) {
            ClickEvent found = findClick(child);
            if (found != null)
                return found;
        }
        return null;
    }
}
