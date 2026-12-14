package me.saif.betterenderchests.share;

import me.saif.betterenderchests.lang.MessageKey;
import me.saif.betterenderchests.lang.placeholder.PlaceholderResult;
import me.saif.betterenderchests.utils.FoliaScheduler;
import org.bukkit.Bukkit;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Makes previews read-only and catches copies that escape anyway.
 * <ol>
 *     <li>While a preview is the top inventory, every click (both inventories, every click type), drag and
 *     creative action is cancelled at LOWEST, and cancelled again at HIGHEST in case another plugin un-cancelled it.</li>
 *     <li>Every copy carries a marker ({@link PreviewItems}); a marked item found outside a preview is deleted, logged
 *     and reported to staff.</li>
 * </ol>
 */
public final class PreviewGuard implements Listener {

    /**
     * Runs a task on the player's thread one tick later (opening another inventory inside a click is not allowed).
     */
    public interface Later {
        void run(Player player, Runnable task);
    }

    private final ShareManager manager;
    private final Later later;
    private final AtomicBoolean warnedUncancel = new AtomicBoolean();

    public PreviewGuard(ShareManager manager) {
        this(manager, (player, task) -> FoliaScheduler.runEntity(manager.plugin(), player, task, null));
    }

    PreviewGuard(ShareManager manager, Later later) {
        this.manager = manager;
        this.later = later;
    }

    public static boolean isPreview(Inventory inventory) {
        return inventory != null && inventory.getHolder() instanceof PreviewHolder;
    }

    public static boolean isPreview(InventoryView view) {
        return view != null && isPreview(view.getTopInventory());
    }

    // ---------------------------------------------------------------- read-only preview

    @EventHandler(priority = EventPriority.LOWEST)
    public void onClick(InventoryClickEvent event) {
        if (!isPreview(event.getView()))
            return;
        deny(event);

        Inventory top = event.getView().getTopInventory();
        PreviewHolder holder = (PreviewHolder) top.getHolder();
        int raw = event.getRawSlot();
        if (!(event.getWhoClicked() instanceof Player) || raw < 0 || raw >= top.getSize())
            return;
        Player player = (Player) event.getWhoClicked();

        PreviewHolder.Button button = holder.buttonAt(raw);
        if (button == PreviewHolder.Button.CLOSE) {
            later(player, player::closeInventory);
            return;
        }
        if (button == PreviewHolder.Button.BACK && holder.getParent() != null) {
            later(player, () -> manager.menu().reopen(player, holder.getParent()));
            return;
        }
        if (event.getClick() == ClickType.RIGHT && manager.menu().canOpenNested(holder, holder.contentAt(raw)))
            later(player, () -> manager.menu().openNested(player, holder, raw));
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClickLate(InventoryClickEvent event) {
        if (isPreview(event.getView()) && !event.isCancelled())
            recancel(event);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDrag(InventoryDragEvent event) {
        if (isPreview(event.getView()))
            deny(event);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDragLate(InventoryDragEvent event) {
        if (isPreview(event.getView()) && !event.isCancelled())
            recancel(event);
    }

    // InventoryCreativeEvent extends InventoryClickEvent, but some servers dispatch it on its own handler list
    @EventHandler(priority = EventPriority.LOWEST)
    public void onCreative(InventoryCreativeEvent event) {
        if (isPreview(event.getView()))
            deny(event);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onMove(InventoryMoveItemEvent event) {
        if (isPreview(event.getSource()) || isPreview(event.getDestination()))
            event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        if (manager.settings().closeOnWorldChange && isPreview(player.getOpenInventory()))
            player.closeInventory();
    }

    private void deny(InventoryInteractEvent event) {
        event.setCancelled(true);
        event.setResult(org.bukkit.event.Event.Result.DENY);
        HumanEntity who = event.getWhoClicked();
        if (who instanceof Player)
            later((Player) who, ((Player) who)::updateInventory);
    }

    private void recancel(InventoryInteractEvent event) {
        deny(event);
        if (warnedUncancel.compareAndSet(false, true)) {
            manager.logger().warning("Another plugin un-cancelled a click in an ender chest preview. "
                    + "OberonEnder cancelled it again; please report which plugin does this.");
        }
    }

    private void later(Player player, Runnable task) {
        later.run(player, task);
    }

    // ---------------------------------------------------------------- leaked copies

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent event) {
        if (!isPreview(event.getInventory()) || !(event.getPlayer() instanceof Player))
            return;
        Player player = (Player) event.getPlayer();
        later(player, () -> purge(player));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        later(player, () -> purge(player));
    }

    // a click anywhere else with a marked item: cancel it and remove the copies
    @EventHandler(priority = EventPriority.LOWEST)
    public void onForeignClick(InventoryClickEvent event) {
        if (isPreview(event.getView()))
            return;
        if (!PreviewItems.isMarked(event.getCurrentItem()) && !PreviewItems.isMarked(event.getCursor()))
            return;
        event.setCancelled(true);
        if (event.getWhoClicked() instanceof Player) {
            Player player = (Player) event.getWhoClicked();
            later(player, () -> purge(player));
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPickup(EntityPickupItemEvent event) {
        Item item = event.getItem();
        if (!PreviewItems.isMarked(item.getItemStack()))
            return;
        event.setCancelled(true);
        int amount = item.getItemStack().getAmount();
        item.remove();
        String name = event.getEntity() instanceof Player ? event.getEntity().getName() : event.getEntity().getType().name();
        report(name, amount);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDrop(PlayerDropItemEvent event) {
        Item item = event.getItemDrop();
        if (!PreviewItems.isMarked(item.getItemStack()))
            return;
        if (event.isCancelled()) {
            // the item goes back into the inventory, remove it from there
            Player player = event.getPlayer();
            later(player, () -> purge(player));
            return;
        }
        int amount = item.getItemStack().getAmount();
        item.remove();
        report(event.getPlayer().getName(), amount);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onItemSpawn(ItemSpawnEvent event) {
        if (PreviewItems.isMarked(event.getEntity().getItemStack())) {
            event.setCancelled(true);
            report("item entity at " + event.getLocation().getBlockX() + " " + event.getLocation().getBlockY() + " "
                    + event.getLocation().getBlockZ(), event.getEntity().getItemStack().getAmount());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlace(BlockPlaceEvent event) {
        if (!PreviewItems.isMarked(event.getItemInHand()))
            return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        later(player, () -> purge(player));
    }

    /**
     * Deletes every marked copy from the player's inventory and cursor.
     *
     * @return how many items were removed
     */
    public int purge(Player player) {
        if (!player.isOnline() || isPreview(player.getOpenInventory()))
            return 0;
        int removed = 0;
        PlayerInventory inventory = player.getInventory();
        ItemStack[] contents = inventory.getContents();
        for (int i = 0; i < contents.length; i++) {
            if (PreviewItems.isMarked(contents[i])) {
                removed += contents[i].getAmount();
                inventory.setItem(i, null);
            }
        }
        ItemStack cursor = player.getItemOnCursor();
        if (PreviewItems.isMarked(cursor)) {
            removed += cursor.getAmount();
            player.setItemOnCursor(null);
        }
        if (removed > 0) {
            player.updateInventory();
            report(player.getName(), removed);
        }
        return removed;
    }

    private void report(String where, int amount) {
        manager.logger().warning("Removed " + amount + " copied ender chest preview item(s) from " + where
                + ". Nothing was lost; the copy should never have left the preview.");
        PlaceholderResult player = PlaceholderResult.of("<player>", where);
        PlaceholderResult count = PlaceholderResult.of("<amount>", String.valueOf(amount));
        for (Player staff : Bukkit.getOnlinePlayers()) {
            if (staff.hasPermission(ShareManager.PERMISSION_ALERT))
                manager.send(staff, MessageKey.SHARE_LEAK_ALERT, player, count);
        }
    }
}
