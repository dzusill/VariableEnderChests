package me.saif.betterenderchests.lang.inventory;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.event.inventory.InventoryOpenEvent;

/**
 * Paper-only title handling. Loaded only when the server is Paper, so Spigot never links the Adventure classes.
 * <p>
 * Titles come from the lang files as legacy strings ({@code §c}, {@code §x§r§r§g§g§b§b}). They must be parsed into
 * real styled components: wrapping them in {@code Component.text(...)} sends the raw section codes to the client,
 * which renders them differently from the parsed title (the colour "flash" on every open).
 */
final class PaperTitle {

    // Same flavour Paper itself uses for legacy strings: section char, hex colours in the §x§r§r§g§g§b§b form.
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
            .character(LegacyComponentSerializer.SECTION_CHAR)
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();

    private PaperTitle() {
    }

    static Component fromLegacy(String legacyTitle) {
        return LEGACY.deserialize(legacyTitle);
    }

    /**
     * Puts the title straight into the open-screen packet. Returns false when this Paper build has no
     * {@code titleOverride}, so the caller can fall back to {@code InventoryView#setTitle}.
     */
    static boolean apply(InventoryOpenEvent event, String legacyTitle) {
        try {
            event.titleOverride(fromLegacy(legacyTitle));
            return true;
        } catch (LinkageError e) {
            return false;
        }
    }
}
