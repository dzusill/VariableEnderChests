package me.saif.betterenderchests.lang;

import net.md_5.bungee.api.ChatColor;

import java.util.Arrays;

public enum MessageKey {

    EC_COMMAND_NO_PERMISSION_SELF("configurable.enderchest-command-messages.no-permission-self", "&cYou do not have permission to open your enderchest via command."),
    EC_COMMAND_NO_PERMISSION_OTHERS("configurable.enderchest-command-messages.no-permission-others", "&cYou do not have permission to view the enderchest of others."),
    RETRIEVAL_COMMAND_NO_PERMISSION_SELF("configurable.retrieval-command-messages.no-permission-self", "&cYou do not have permission to open your retrieval inventory via command."),
    RETRIEVAL_COMMAND_NO_PERMISSION_OTHERS("configurable.retrieval-command-messages.no-permission-others", "&cYou do not have permission to view the retrieval inventory of others."),
    RETRIEVAL_COMMAND_NOTHING_TO_RETRIEVE_SELF("configurable.retrieval-command-messages.nothing-to-retrieve-self", "&cYou have no items to retrieve."),
    RETRIEVAL_COMMAND_NOTHING_TO_RETRIEVE_OTHERS("configurable.retrieval-command-messages.nothing-to-retrieve-others", "&c<player> has no items to retrieve."),
    EC_COMMAND_WORLD_DISABLED("configurable.enderchest-command-messages.world-disabled", "&cThis command is disabled in this world"),
    COMMAND_CONSOLE_ONLY("configurable.command-console-only", "&cYou can only use this command from the console."),
    COMMAND_PLAYER_ONLY("internal.command.command-player-only", "You must be a player to use this command"),
    NO_ENDERCHEST_SELF("configurable.no-rows", "&cYou do not have an enderchest."),
    NO_PERMISSION_USE("configurable.no-permission-use", "&cYou do not have permission to use ender chests."),
    NO_ENDERCHEST_OTHER("configurable.no-enderchest-found", "&c<player> does not have an enderchest."),
    COMMAND_USAGE("configurable.command-usage", "&cUsage: <command>"),
    BLACKLIST_MESSAGE("configurable.blacklisted-message", "&cYou cannot put that item into an ender chest."),

    ENDERCHEST_1_ROWS("configurable.enderchest-names.1-rows","&7<player>'s Enderchest"),
    ENDERCHEST_2_ROWS("configurable.enderchest-names.2-rows","&7<player>'s Enderchest"),
    ENDERCHEST_3_ROWS("configurable.enderchest-names.3-rows","&7<player>'s Enderchest"),
    ENDERCHEST_4_ROWS("configurable.enderchest-names.4-rows","&7<player>'s Enderchest"),
    ENDERCHEST_5_ROWS("configurable.enderchest-names.5-rows","&7<player>'s Enderchest"),
    ENDERCHEST_6_ROWS("configurable.enderchest-names.6-rows","&7<player>'s Enderchest"),
    RETRIEVAL_NAME("configurable.enderchest-names.retrieval", "&7<player>'s Lost EnderchestItems"),

    // Ender chest preview sharing (/ecshare and [ec] in chat). A message whose lines are all empty is not sent.
    SHARE_CHAT_TOKEN("configurable.share.chat-token", "&5[&d<player>'s Ender Chest&5]"),
    SHARE_BUTTON("configurable.share.button", "&d&n[View]"),
    SHARE_HOVER("configurable.share.hover", "&d<player>'s Ender Chest", "&7Items: &f<items> &8(<stacks> stacks)", "<top-items>", "", "&eClick to preview"),
    SHARE_HOVER_ITEM_LINE("configurable.share.hover-item-line", "&8- &f<amount>x &7<item>"),
    SHARE_HOVER_MORE("configurable.share.hover-more", "&8and <more> more..."),
    SHARE_BROADCAST("configurable.share.broadcast", "&d<player> &7is sharing their ender chest: <button>"),
    SHARE_PRIVATE_SENT("configurable.share.private-sent", "&7You shared your ender chest with &d<target>&7: <button>"),
    SHARE_PRIVATE_RECEIVED("configurable.share.private-received", "&d<player> &7shared their ender chest with you: <button>"),
    SHARE_COOLDOWN("configurable.share.cooldown", "&cPlease wait &f<time> &cbefore sharing your ender chest again."),
    SHARE_EMPTY("configurable.share.empty", "&cYour ender chest is empty, there is nothing to share."),
    SHARE_EXPIRED("configurable.share.expired", "&cThis ender chest preview has expired."),
    SHARE_NOT_ALLOWED("configurable.share.not-allowed", "&cThis ender chest was shared with someone else."),
    SHARE_NO_PERMISSION("configurable.share.no-permission", "&cYou do not have permission to share your ender chest."),
    SHARE_NO_PERMISSION_VIEW("configurable.share.no-permission-view", "&cYou do not have permission to view shared ender chests."),
    SHARE_NO_PERMISSION_PRIVATE("configurable.share.no-permission-private", "&cYou do not have permission to share your ender chest with a single player."),
    SHARE_NO_PERMISSION_ADMIN("configurable.share.no-permission-admin", "&cYou do not have permission to manage the shares of other players."),
    SHARE_CREATIVE_BLOCKED("configurable.share.creative-blocked", "&cYou cannot open ender chest previews in creative mode."),
    SHARE_DISABLED("configurable.share.disabled", "&cEnder chest sharing is disabled."),
    SHARE_BROADCAST_DISABLED("configurable.share.broadcast-disabled", "&cType &f[ec] &cin chat or use &f/<command> <player> &cto share your ender chest."),
    SHARE_SELF("configurable.share.cannot-share-self", "&cYou cannot share your ender chest with yourself."),
    SHARE_PLAYER_OFFLINE("configurable.share.player-offline", "&c<player> is not online."),
    SHARE_REVOKED("configurable.share.revoked", "&7Removed &f<count> &7of your active ender chest shares."),
    SHARE_REVOKED_OTHER("configurable.share.revoked-other", "&7Removed &f<count> &7active ender chest shares of &d<player>&7."),
    SHARE_OWNER_NOTIFY("configurable.share.owner-notify", "&d<viewer> &7is looking at your shared ender chest."),
    SHARE_USAGE("configurable.share.usage",
            "&d/<command> &7- share your ender chest in chat",
            "&d/<command> <player> &7- share it with one player",
            "&d/<command> revoke &7- remove your active shares",
            "&7You can also type &d[ec] &7in chat."),
    SHARE_USAGE_ADMIN("configurable.share.usage-admin",
            "&d/<command> list &7- all active shares",
            "&d/<command> revoke <player> &7- remove the shares of a player"),
    SHARE_LIST_HEADER("configurable.share.list-header", "&dActive ender chest shares: &f<count>"),
    SHARE_LIST_ENTRY("configurable.share.list-entry", "&8- &f<player> &8(<id>) &7<type>&7, expires in &f<time>"),
    SHARE_LIST_PUBLIC("configurable.share.list-public", "public"),
    SHARE_LIST_PRIVATE("configurable.share.list-private", "private to <target>"),
    SHARE_LIST_EMPTY("configurable.share.list-empty", "&7There are no active ender chest shares."),
    SHARE_LEAK_ALERT("configurable.share.leak-alert", "&c[OberonEnder] Removed &f<amount> &ccopied preview item(s) from &f<player>&c. Nothing was lost, but please report how it happened."),
    SHARE_TIME_MINUTES("configurable.share.time-minutes", "<minutes>m <seconds>s"),
    SHARE_TIME_SECONDS("configurable.share.time-seconds", "<seconds>s"),
    SHARE_GUI_TITLE("configurable.share.gui.title", "&8<player>'s Ender Chest &7(preview)"),
    SHARE_GUI_NESTED_TITLE("configurable.share.gui.nested-title", "&8<item> &7(preview)"),
    SHARE_GUI_INFO_NAME("configurable.share.gui.info-name", "&d<player>"),
    SHARE_GUI_INFO_LORE("configurable.share.gui.info-lore", "&7Items: &f<items>", "&7Shared &f<age> &7ago", "&7Expires in &f<time>", "", "&8Read-only preview"),
    SHARE_GUI_CLOSE_NAME("configurable.share.gui.close-name", "&cClose"),
    SHARE_GUI_CLOSE_LORE("configurable.share.gui.close-lore", "&7Close the preview"),
    SHARE_GUI_BACK_NAME("configurable.share.gui.back-name", "&eBack"),
    SHARE_GUI_BACK_LORE("configurable.share.gui.back-lore", "&7Back to the previous view"),
    SHARE_GUI_FILLER_NAME("configurable.share.gui.filler-name", " "),
    SHARE_GUI_NESTED_HINT("configurable.share.gui.nested-hint", "", "&eRight-click to look inside"),

    ALL_PLAYERS_OFFLINE("internal.converter.all-players-offline", "All players must be offline to use this command"),
    NOT_VALID_CONVERTER("internal.converter.not-valid-conveter", "That is not a valid converter."),
    LIST_VALID_CONVERTERS("internal.converter.list-valid-convenrters", "The valid converters are listed below"),
    CONFIRM_CONVERTER("internal.converter.confirm-converter", "You need to execute this command again to be sure that you would like to convert.",
            "This may result in everyone online being kicked from the server or major lag.",
            "This will also result in the loss of all data being stored by this plugin",
            "Proceed with caution!"),
    CONVERSION_STARTING("internal.converter.conversion-start", "Conversion from <converter> is starting."),
    CONVERSION_SUCCESS("internal.converter.conversion-success", "Conversion successfully finished"),
    CONVERSION_FAILURE("internal.converter.conversion-failure", "Conversion failed"),

    ENDERCHEST_LOAD_FAILED("internal.enderchest.load-failed", "&cYour enderchest could not be loaded, so it has been locked to protect your items.",
            "&cPlease contact an administrator."),
    CLEARED_ENDERCHEST("internal.enderchest.cleared-enderchest", "Cleared the enderchest of <player>"),
    CONFIRM_CLEAR_ENDERCHEST("internal.enderchest.confirm-clear", "Are you sure you wish to clear the enderchest of <player>",
            "Run this command again within <seconds> seconds to confirm"),

    BLACKLIST_INVALID_ITEM("internal.blacklist.invalid-type", "Blacklisted item by the name of <type> found. This is not a valid minecraft material. Ignoring..."),
    ENDERCHEST_CONSOLE_USAGE("internal.command.enderchest-console-usage", "Usage: /enderchest <Player> [(Optional)Other Player] - Opens the enderchest for 'Player'. If 'Other Player' is specified, The enderchest of 'Other Player' will be opened for 'Player'"),
    RETRIEVAL_CONSOLE_USAGE("internal.command.retrieval-console-usage", "Usage: /retrieveender <Player> [(Optional)Other Player] - Opens the enderchest retriever for 'Player'. If 'Other Player' is specified, The enderchest retriever of 'Other Player' will be opened for 'Player'"),
    PLAYER_NEEDED_ONLINE("internal.command.player-needed-online", "<player> must be online to run that command."),
    CONSOLE_OPENED_ENDERCHEST("internal.command.console-opened-enderchest", "Opened <target>'s enderchest for <player>"),
    CONSOLE_OPENED_RETRIEVER("internal.command.console-opened-retriever", "Opened <target>'s enderchest retriever for <player>");

    private final String path;
    private final String[] def;
    private final String[] translated;

    MessageKey(String path, String... def) {
        this.path = path;
        this.def = def;
        this.translated = Arrays.stream(def).map(s -> ChatColor.translateAlternateColorCodes('&', s)).toArray(String[]::new);
    }

    public String getPath() {
        return path;
    }

    public String[] getDefault() {
        return def;
    }

    public String[] getTranslated() {
        return translated;
    }
}
