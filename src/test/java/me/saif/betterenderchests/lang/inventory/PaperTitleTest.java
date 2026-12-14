package me.saif.betterenderchests.lang.inventory;

import me.saif.betterenderchests.utils.ColorUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Video from Oberon (2026-11-13): on every open the title showed for one tick as
 * gray/gold/purple/dark red/aqua/green/blue/black letters, then switched to the red gradient.
 * The first title was {@code Component.text(legacyString)}: the client reads the raw {@code §x§c§2§1§8§0§7}
 * one code at a time, so every letter took the colour of the last hex digit (C21807 -> §7 gray, C81806 -> §6 gold...).
 */
class PaperTitleTest {

    // The live server's title (lang/english.yml), see ColorUtilTest.
    private static final String LIVE_TITLE = "<#C21807> 🪎 &#C21807&lE&#C81806&ln&#CE1806&ld&#D41805&le&#DA1804&lr "
            + "&#E71803&lC&#ED1802&lh&#F31801&le&#F91801&ls&#FF1800&lt";

    @Test
    void liveTitleKeepsItsHexGradient() {
        Component title = PaperTitle.fromLegacy(ColorUtil.translate(LIVE_TITLE));

        List<TextComponent> letters = new ArrayList<>();
        collect(title, letters);

        assertEquals(" 🪎 Ender Chest", plain(letters));
        assertColor(letters, "E", 0xC21807);
        assertColor(letters, "n", 0xC81806);
        assertColor(letters, "r", 0xDA1804);
        assertColor(letters, "C", 0xE71803);
        assertColor(letters, "s", 0xF91801);
        assertColor(letters, "t", 0xFF1800);
        for (TextComponent letter : letters) {
            if (!letter.content().isBlank() && !letter.content().contains("🪎"))
                assertEquals(TextDecoration.State.TRUE, letter.decoration(TextDecoration.BOLD), letter.content());
        }
    }

    @Test
    void noRawSectionCodesReachTheClient() {
        List<TextComponent> parts = new ArrayList<>();
        collect(PaperTitle.fromLegacy(ColorUtil.translate(LIVE_TITLE)), parts);

        for (TextComponent part : parts)
            assertFalse(part.content().indexOf('§') >= 0, "raw section code in: " + part.content());

        // The old code sent exactly this, which is what the client drew as the rainbow.
        assertTrue(Component.text(ColorUtil.translate(LIVE_TITLE)).content().contains("§x§c§2§1§8§0§7"));
    }

    @Test
    void simpleLegacyTitle() {
        List<TextComponent> parts = new ArrayList<>();
        collect(PaperTitle.fromLegacy(ColorUtil.translate("&cEnder Chest")), parts);

        assertEquals("Ender Chest", plain(parts));
        assertEquals(NamedTextColor.RED, colorOf(parts, "Ender Chest"));
    }

    @Test
    void applyPutsTheParsedTitleIntoTheOpenPacket() {
        InventoryOpenEvent event = mock(InventoryOpenEvent.class);
        String legacy = ColorUtil.translate("&cEnder Chest");

        assertTrue(PaperTitle.apply(event, legacy));
        verify(event).titleOverride(PaperTitle.fromLegacy(legacy));
    }

    /** Flattens the tree; every part carries the style it inherits from its parents. */
    private static void collect(Component c, List<TextComponent> out) {
        if (c instanceof TextComponent t && !t.content().isEmpty())
            out.add(t);
        for (Component child : c.children())
            collect(child.style(child.style().merge(c.style(), Style.Merge.Strategy.IF_ABSENT_ON_TARGET)), out);
    }

    private static String plain(List<TextComponent> parts) {
        StringBuilder sb = new StringBuilder();
        parts.forEach(p -> sb.append(p.content()));
        return sb.toString();
    }

    private static TextColor colorOf(List<TextComponent> parts, String content) {
        return parts.stream().filter(p -> p.content().equals(content)).findFirst().orElseThrow().color();
    }

    /** Colour of the first occurrence of {@code letter}, whichever part it sits in. */
    private static void assertColor(List<TextComponent> parts, String letter, int rgb) {
        for (TextComponent part : parts) {
            if (part.content().contains(letter)) {
                assertNotNull(part.color(), letter + " in " + parts);
                assertEquals(rgb, part.color().value(), letter + " in " + parts);
                return;
            }
        }
        fail(letter + " not found in " + parts);
    }
}
