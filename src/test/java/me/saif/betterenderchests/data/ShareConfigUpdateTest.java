package me.saif.betterenderchests.data;

import me.saif.betterenderchests.share.ShareSettings;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Config v9 -> v10 adds the 'share' section from the bundled config.yml and never changes what the owner set.
 */
class ShareConfigUpdateTest {

    private static YamlConfiguration bundled() {
        return YamlConfiguration.loadConfiguration(new InputStreamReader(
                Objects.requireNonNull(ShareConfigUpdateTest.class.getResourceAsStream("/config.yml")), StandardCharsets.UTF_8));
    }

    @Test
    void bundledConfigIsVersion10AndHasTheShareSection() {
        YamlConfiguration bundled = bundled();
        assertEquals(10, bundled.getInt("config-version"));
        assertTrue(bundled.isConfigurationSection("share"));
    }

    @Test
    void missingSectionIsAddedWithComments() throws InvalidConfigurationException {
        YamlConfiguration owner = new YamlConfiguration();
        owner.loadFromString("config-version: 9\ndefault-rows: 4\n");

        ConfigUpdater.copyMissing(owner, bundled(), "share", true);

        assertEquals(4, owner.getInt("default-rows"));
        assertTrue(owner.getBoolean("share.enabled"));
        assertEquals(30, owner.getInt("share.cooldown-seconds"));
        assertEquals(List.of("[ec]", "[enderchest]", "[echest]"), owner.getStringList("share.chat.tokens"));
        assertEquals("BARRIER", owner.getString("share.gui.close-button.material"));
        assertFalse(owner.getComments("share").isEmpty(), "the section comment explains the feature");
        assertFalse(owner.getComments("share.cooldown-seconds").isEmpty());
    }

    @Test
    void ownerValuesAreKept() throws InvalidConfigurationException {
        YamlConfiguration owner = new YamlConfiguration();
        owner.loadFromString("share:\n  cooldown-seconds: 5\n  chat:\n    tokens: ['[ender]']\n");

        ConfigUpdater.copyMissing(owner, bundled(), "share", true);

        assertEquals(5, owner.getInt("share.cooldown-seconds"));
        assertEquals(List.of("[ender]"), owner.getStringList("share.chat.tokens"));
        // the rest is filled in
        assertEquals(600, owner.getInt("share.expire-seconds"));
        assertTrue(owner.getBoolean("share.chat.enabled"));
    }

    @Test
    void settingsReadTheBundledDefaults() {
        YamlConfiguration config = bundled();
        config.set("share.sounds", null); // org.bukkit.Sound needs a running server
        ShareSettings settings = new ShareSettings(config, Logger.getLogger("test"));
        assertTrue(settings.enabled);
        assertEquals("ecshare", settings.commandName);
        assertEquals(List.of("shareec", "ecs"), settings.commandAliases);
        assertEquals(30_000, settings.cooldownMillis);
        assertEquals(600_000, settings.expireMillis);
        assertEquals(3, settings.maxActivePerPlayer);
        assertEquals(1, settings.maxTokensPerMessage);
        assertFalse(settings.allowEmpty);
        assertTrue(settings.blockCreativeViewers);
        assertEquals(4, settings.infoSlot);
        assertEquals(8, settings.closeSlot);
        assertEquals(0, settings.backSlot);
    }

    @Test
    void badValuesFallBackSafely() throws InvalidConfigurationException {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("share:\n  cooldown-seconds: -4\n  expire-seconds: 0\n  max-active-per-player: 0\n"
                + "  gui:\n    close-button:\n      material: NOT_AN_ITEM\n      slot: 42\n  chat:\n    tokens: ['', '  ']\n");
        ShareSettings settings = new ShareSettings(config, Logger.getLogger("test"));
        assertEquals(0, settings.cooldownMillis);
        assertEquals(10_000, settings.expireMillis, "a share must stay open at least a few seconds");
        assertEquals(1, settings.maxActivePerPlayer);
        assertEquals(org.bukkit.Material.BARRIER, settings.closeMaterial);
        assertEquals(8, settings.closeSlot);
        assertTrue(settings.chatTokens.isEmpty());
    }
}
