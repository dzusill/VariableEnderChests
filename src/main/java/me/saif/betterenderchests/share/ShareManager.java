package me.saif.betterenderchests.share;

import me.saif.betterenderchests.OberonEnder;
import me.saif.betterenderchests.enderchest.EnderChest;
import me.saif.betterenderchests.lang.MessageKey;
import me.saif.betterenderchests.lang.placeholder.PlaceholderResult;
import me.saif.betterenderchests.utils.FoliaScheduler;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.regex.Pattern;

/**
 * Ender chest preview sharing: creates the read-only copies, sends the clickable messages and opens the preview.
 * Paper only (the messages are Adventure components).
 */
public final class ShareManager {

    public static final String PERMISSION_SHARE = "enderchest.share";
    public static final String PERMISSION_VIEW = "enderchest.share.view";
    public static final String PERMISSION_PRIVATE = "enderchest.share.private";
    public static final String PERMISSION_BYPASS_COOLDOWN = "enderchest.share.bypass-cooldown";
    public static final String PERMISSION_ADMIN = "enderchest.share.admin";
    public static final String PERMISSION_ALERT = "enderchest.share.alert";

    private final OberonEnder plugin;
    private final ShareService service = new ShareService(System::currentTimeMillis);
    private final PreviewMenu menu;
    private volatile ShareSettings settings;
    private volatile Pattern tokenPattern;
    // the command registered at startup; renaming it needs a restart, so clicks keep using this one
    private volatile String commandName;

    public ShareManager(OberonEnder plugin) {
        this.plugin = plugin;
        PreviewItems.init(plugin);
        this.menu = new PreviewMenu(this);
        reload();
        this.commandName = settings.commandName;
    }

    public void reload() {
        ShareSettings loaded = new ShareSettings(plugin.getConfig(), plugin.getLogger());
        this.tokenPattern = loaded.chatTokens.isEmpty() ? null : ShareText.tokenPattern(loaded.chatTokens);
        this.settings = loaded;
    }

    public ShareSettings settings() {
        return settings;
    }

    public Pattern tokenPattern() {
        return tokenPattern;
    }

    public OberonEnder plugin() {
        return plugin;
    }

    public java.util.logging.Logger logger() {
        return plugin.getLogger();
    }

    public ShareService service() {
        return service;
    }

    public PreviewMenu menu() {
        return menu;
    }

    public void setCommandName(String commandName) {
        this.commandName = commandName;
    }

    public String commandName() {
        return commandName;
    }

    // ---------------------------------------------------------------- creating a share

    /**
     * Freezes the owner's ender chest into a share. Must run on the owner's thread (main thread, or the owner's
     * region on Folia). Tells the owner why when it cannot share.
     *
     * @param onlyViewer the one player who may open it, or null for a public share
     * @return the share, or null when nothing was shared
     */
    public ShareSnapshot createShare(Player owner, Player onlyViewer) {
        ShareSettings st = this.settings;
        if (!st.enabled) {
            deny(owner, MessageKey.SHARE_DISABLED);
            return null;
        }
        if (!owner.hasPermission(PERMISSION_SHARE)) {
            deny(owner, MessageKey.SHARE_NO_PERMISSION);
            return null;
        }
        if (plugin.getDisabledWorlds().contains(owner.getWorld().getName())) {
            deny(owner, MessageKey.EC_COMMAND_WORLD_DISABLED);
            return null;
        }

        long left = owner.hasPermission(PERMISSION_BYPASS_COOLDOWN) ? 0 : service.cooldownLeft(owner.getUniqueId(), st.cooldownMillis);
        if (left > 0) {
            deny(owner, MessageKey.SHARE_COOLDOWN, PlaceholderResult.of("<time>", formatTime(owner, left)));
            return null;
        }

        int rows = plugin.getEnderChestManager().getNumRows(owner);
        if (rows <= 0) {
            deny(owner, MessageKey.NO_ENDERCHEST_SELF);
            return null;
        }

        EnderChest chest = plugin.getEnderChestManager().getEnderChest(owner);
        if (chest == null) {
            plugin.getLogger().severe("Ender chest of online player " + owner.getName() + " could not be found, nothing was shared.");
            return null;
        }
        // an unreadable chest is shown as empty in memory; sharing that would only confuse people
        if (chest.isLoadFailed()) {
            deny(owner, MessageKey.ENDERCHEST_LOAD_FAILED);
            return null;
        }

        rows = Math.min(rows, 6);
        ItemStack[] all = chest.getContents();
        ItemStack[] items = new ItemStack[rows * 9];
        for (int i = 0; i < items.length && i < all.length; i++)
            items[i] = PreviewItems.markedCopy(all[i]);

        if (!st.allowEmpty && PreviewItems.countStacks(items) == 0) {
            deny(owner, MessageKey.SHARE_EMPTY);
            return null;
        }

        long now = service.now();
        ShareSnapshot snapshot = new ShareSnapshot(service.newId(), owner.getUniqueId(), owner.getName(), rows, items,
                now, now + st.expireMillis, onlyViewer == null ? null : onlyViewer.getUniqueId());
        service.register(snapshot, st.maxActivePerPlayer);

        if (st.logShares) {
            plugin.getLogger().info(owner.getName() + " shared their ender chest (" + snapshot.getId() + ", "
                    + PreviewItems.countItems(items) + " items, "
                    + (onlyViewer == null ? "public" : "private to " + onlyViewer.getName()) + ")");
        }
        st.shareSound.play(owner, owner.getLocation());
        return snapshot;
    }

    /**
     * Runs {@code task} on the owner's thread and waits for it (at most 2 seconds). Used by the async chat event,
     * which must not read the ender chest from its own thread.
     */
    public <T> T callOnOwnerThread(Player owner, Supplier<T> task) {
        CompletableFuture<T> future = new CompletableFuture<>();
        FoliaScheduler.runEntity(plugin, owner, () -> {
            try {
                future.complete(task.get());
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
        }, () -> future.complete(null));
        try {
            return future.get(2, TimeUnit.SECONDS);
        } catch (Exception e) {
            plugin.getLogger().log(Level.WARNING, "Could not share the ender chest of " + owner.getName() + " from chat", e);
            return null;
        }
    }

    // ---------------------------------------------------------------- messages

    /**
     * The clickable text for one viewer, in the viewer's language.
     */
    public Component button(CommandSender viewer, ShareSnapshot snapshot, MessageKey textKey) {
        String text = String.join(" ", message(viewer, textKey, owner(snapshot)));
        Component hover = ShareText.lines(hoverLines(viewer, snapshot));
        return ShareText.clickable(ShareText.legacy(text), hover, "/" + commandName + " view " + snapshot.getId());
    }

    public List<String> hoverLines(CommandSender viewer, ShareSnapshot snapshot) {
        ItemStack[] items = snapshot.getItems();
        String[] template = message(viewer, MessageKey.SHARE_HOVER, owner(snapshot),
                PlaceholderResult.of("<items>", String.valueOf(PreviewItems.countItems(items))),
                PlaceholderResult.of("<stacks>", String.valueOf(PreviewItems.countStacks(items))),
                PlaceholderResult.of("<rows>", String.valueOf(snapshot.getRows())));

        List<String> lines = new ArrayList<>();
        for (String line : template) {
            if (!line.trim().equals("<top-items>")) {
                lines.add(line);
                continue;
            }
            int top = settings.hoverTopItems;
            if (top <= 0)
                continue;
            List<Map.Entry<Material, Integer>> totals = PreviewItems.totalsByMaterial(items);
            for (int i = 0; i < totals.size() && i < top; i++) {
                Map.Entry<Material, Integer> entry = totals.get(i);
                lines.addAll(Arrays.asList(message(viewer, MessageKey.SHARE_HOVER_ITEM_LINE,
                        PlaceholderResult.of("<amount>", String.valueOf(entry.getValue())),
                        PlaceholderResult.of("<item>", PreviewItems.prettyName(entry.getKey())))));
            }
            if (totals.size() > top) {
                lines.addAll(Arrays.asList(message(viewer, MessageKey.SHARE_HOVER_MORE,
                        PlaceholderResult.of("<more>", String.valueOf(totals.size() - top)))));
            }
        }
        return lines;
    }

    /**
     * Sends {@code key} to each online player with the {@code <button>} placeholder made clickable.
     */
    public void broadcast(ShareSnapshot snapshot) {
        for (Player player : Bukkit.getOnlinePlayers())
            sendWithButton(player, MessageKey.SHARE_BROADCAST, snapshot);
        sendWithButton(Bukkit.getConsoleSender(), MessageKey.SHARE_BROADCAST, snapshot);
    }

    public void sendPrivate(ShareSnapshot snapshot, Player owner, Player target) {
        sendWithButton(owner, MessageKey.SHARE_PRIVATE_SENT, snapshot, PlaceholderResult.of("<target>", target.getName()));
        sendWithButton(target, MessageKey.SHARE_PRIVATE_RECEIVED, snapshot);
    }

    private void sendWithButton(CommandSender receiver, MessageKey key, ShareSnapshot snapshot, PlaceholderResult... extra) {
        PlaceholderResult[] placeholders = Arrays.copyOf(extra, extra.length + 1);
        placeholders[extra.length] = owner(snapshot);
        String[] lines = message(receiver, key, placeholders);
        if (isBlank(lines))
            return;
        Component button = button(receiver, snapshot, MessageKey.SHARE_BUTTON);
        for (String line : lines)
            receiver.sendMessage(ShareText.withComponent(line, "<button>", button));
    }

    /**
     * Sends a lang message unless every line of it is empty (that is how owners turn a message off).
     */
    public void send(CommandSender receiver, MessageKey key, PlaceholderResult... placeholders) {
        String[] lines = message(receiver, key, placeholders);
        if (isBlank(lines))
            return;
        for (String line : lines)
            receiver.sendMessage(line);
    }

    public void deny(CommandSender receiver, MessageKey key, PlaceholderResult... placeholders) {
        send(receiver, key, placeholders);
        if (receiver instanceof Player)
            settings.deniedSound.play((Player) receiver, ((Player) receiver).getLocation());
    }

    public String[] message(CommandSender receiver, MessageKey key, PlaceholderResult... placeholders) {
        return plugin.getMessenger().getMessage(receiver, key, placeholders);
    }

    public String formatTime(CommandSender receiver, long millis) {
        long[] ms = PreviewItems.minutesSeconds(millis);
        PlaceholderResult minutes = PlaceholderResult.of("<minutes>", String.valueOf(ms[0]));
        PlaceholderResult seconds = PlaceholderResult.of("<seconds>", String.valueOf(ms[1]));
        MessageKey key = ms[0] > 0 ? MessageKey.SHARE_TIME_MINUTES : MessageKey.SHARE_TIME_SECONDS;
        return String.join(" ", message(receiver, key, minutes, seconds));
    }

    static boolean isBlank(String[] lines) {
        for (String line : lines) {
            if (line != null && !line.trim().isEmpty())
                return false;
        }
        return true;
    }

    private static PlaceholderResult owner(ShareSnapshot snapshot) {
        return PlaceholderResult.of("<player>", snapshot.getOwnerName());
    }

    // ---------------------------------------------------------------- viewing

    public void openPreview(Player viewer, String id) {
        ShareSettings st = this.settings;
        if (!st.enabled) {
            deny(viewer, MessageKey.SHARE_DISABLED);
            return;
        }
        if (!viewer.hasPermission(PERMISSION_VIEW)) {
            deny(viewer, MessageKey.SHARE_NO_PERMISSION_VIEW);
            return;
        }
        ShareSnapshot snapshot = id == null ? null : service.get(id);
        if (snapshot == null) {
            deny(viewer, MessageKey.SHARE_EXPIRED);
            return;
        }
        if (!snapshot.canView(viewer.getUniqueId(), viewer.hasPermission(PERMISSION_ADMIN))) {
            deny(viewer, MessageKey.SHARE_NOT_ALLOWED);
            return;
        }
        if (st.blockCreativeViewers && viewer.getGameMode() == GameMode.CREATIVE) {
            deny(viewer, MessageKey.SHARE_CREATIVE_BLOCKED);
            return;
        }

        menu.open(viewer, snapshot);
        st.openSound.play(viewer, viewer.getLocation());

        if (st.notifyOwnerOnView && !viewer.getUniqueId().equals(snapshot.getOwnerId()) && snapshot.markNotified(viewer.getUniqueId())) {
            Player owner = Bukkit.getPlayer(snapshot.getOwnerId());
            if (owner != null)
                send(owner, MessageKey.SHARE_OWNER_NOTIFY, PlaceholderResult.of("<viewer>", viewer.getName()));
        }
    }

    /**
     * Closes every open preview. Called on disable: without the plugin's listeners an open preview would no longer
     * be guarded.
     */
    public void closeAllPreviews() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            try {
                if (!(player.getOpenInventory().getTopInventory().getHolder() instanceof PreviewHolder))
                    continue;
                // empty it first: even if closing fails (Folia, other region) there is nothing left to take
                player.getOpenInventory().getTopInventory().clear();
                player.closeInventory();
            } catch (Throwable t) {
                plugin.getLogger().log(Level.WARNING, "Could not close the ender chest preview of " + player.getName(), t);
            }
        }
        service.clear();
    }
}
