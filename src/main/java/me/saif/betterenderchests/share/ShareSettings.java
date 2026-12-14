package me.saif.betterenderchests.share;

import me.saif.betterenderchests.enderchest.SoundSetting;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;

import java.util.*;
import java.util.logging.Logger;

/**
 * The {@code share:} section of config.yml, read once per (re)load. Texts and colours live in the lang files;
 * this holds the switches, times, limits, materials, slots and sounds.
 */
public final class ShareSettings {

    public final boolean enabled;

    public final String commandName;
    public final List<String> commandAliases;
    public final boolean publicBroadcast;

    public final boolean chatEnabled;
    public final List<String> chatTokens;
    public final int maxTokensPerMessage;

    public final long cooldownMillis;
    public final long expireMillis;
    public final int maxActivePerPlayer;
    public final boolean allowEmpty;
    public final boolean blockCreativeViewers;
    public final boolean closeOnWorldChange;
    public final boolean notifyOwnerOnView;
    public final int hoverTopItems;
    public final boolean logShares;

    public final boolean nestedShulkers;
    public final boolean nestedBundles;
    public final int nestedMaxDepth;

    public final boolean controlRow;
    public final Material filler;
    public final boolean infoEnabled;
    public final Material infoMaterial;
    public final int infoSlot;
    public final boolean closeEnabled;
    public final Material closeMaterial;
    public final int closeSlot;
    public final Material backMaterial;
    public final int backSlot;

    public final SoundSetting shareSound;
    public final SoundSetting openSound;
    public final SoundSetting deniedSound;

    public ShareSettings(ConfigurationSection root, Logger logger) {
        ConfigurationSection s = root.getConfigurationSection("share");
        if (s == null)
            s = new MemoryConfiguration();

        this.enabled = s.getBoolean("enabled", true);

        this.commandName = nonBlank(s.getString("command.name"), "ecshare").toLowerCase(Locale.ROOT);
        List<String> aliases = new ArrayList<>();
        for (String alias : s.getStringList("command.aliases")) {
            if (alias != null && !alias.trim().isEmpty())
                aliases.add(alias.trim().toLowerCase(Locale.ROOT));
        }
        this.commandAliases = Collections.unmodifiableList(aliases);
        this.publicBroadcast = s.getBoolean("command.public-broadcast", true);

        this.chatEnabled = s.getBoolean("chat.enabled", true);
        List<String> tokens = new ArrayList<>();
        for (String token : s.getStringList("chat.tokens")) {
            if (token != null && !token.trim().isEmpty())
                tokens.add(token.trim());
        }
        this.chatTokens = Collections.unmodifiableList(tokens);
        this.maxTokensPerMessage = Math.max(1, s.getInt("chat.max-tokens-per-message", 1));

        this.cooldownMillis = Math.max(0, s.getLong("cooldown-seconds", 30)) * 1000L;
        this.expireMillis = Math.max(10, s.getLong("expire-seconds", 600)) * 1000L;
        this.maxActivePerPlayer = Math.max(1, s.getInt("max-active-per-player", 3));
        this.allowEmpty = s.getBoolean("allow-empty", false);
        this.blockCreativeViewers = s.getBoolean("block-creative-viewers", true);
        this.closeOnWorldChange = s.getBoolean("close-on-world-change", true);
        this.notifyOwnerOnView = s.getBoolean("notify-owner-on-view", false);
        this.hoverTopItems = Math.max(0, s.getInt("hover-top-items", 5));
        this.logShares = s.getBoolean("log-shares", true);

        this.nestedShulkers = s.getBoolean("nested-preview.shulker-boxes", true);
        this.nestedBundles = s.getBoolean("nested-preview.bundles", true);
        this.nestedMaxDepth = Math.max(1, s.getInt("nested-preview.max-depth", 3));

        this.controlRow = s.getBoolean("gui.control-row", true);
        this.filler = material(s.getString("gui.filler"), Material.BLACK_STAINED_GLASS_PANE, "share.gui.filler", logger, true);
        this.infoEnabled = s.getBoolean("gui.info-item.enabled", true);
        this.infoMaterial = material(s.getString("gui.info-item.material"), Material.PLAYER_HEAD, "share.gui.info-item.material", logger, false);
        this.infoSlot = slot(s.getInt("gui.info-item.slot", 4));
        this.closeEnabled = s.getBoolean("gui.close-button.enabled", true);
        this.closeMaterial = material(s.getString("gui.close-button.material"), Material.BARRIER, "share.gui.close-button.material", logger, false);
        this.closeSlot = slot(s.getInt("gui.close-button.slot", 8));
        this.backMaterial = material(s.getString("gui.back-button.material"), Material.ARROW, "share.gui.back-button.material", logger, false);
        this.backSlot = slot(s.getInt("gui.back-button.slot", 0));

        this.shareSound = SoundSetting.load(s.getConfigurationSection("sounds.share"), null, "share.sounds.share", logger);
        this.openSound = SoundSetting.load(s.getConfigurationSection("sounds.open"), null, "share.sounds.open", logger);
        this.deniedSound = SoundSetting.load(s.getConfigurationSection("sounds.denied"), null, "share.sounds.denied", logger);
    }

    private static String nonBlank(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }

    private static int slot(int slot) {
        return Math.max(0, Math.min(8, slot));
    }

    private static Material material(String name, Material fallback, String path, Logger logger, boolean airAllowed) {
        if (name == null || name.trim().isEmpty())
            return fallback;
        Material material = Material.matchMaterial(name.trim());
        if (material == null || (!airAllowed && PreviewItems.isAir(material))) {
            logger.warning("Unknown item '" + name + "' at " + path + ". Using " + fallback + " instead.");
            return fallback;
        }
        return material;
    }
}
