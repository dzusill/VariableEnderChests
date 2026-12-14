package me.saif.betterenderchests.share;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Every way a client can interact with an open preview must end cancelled, whatever the slot or click type.
 */
class PreviewGuardTest {

    private static final int CONTENT = 27;
    private static final int TOP_SIZE = CONTENT + 9;
    private static final int CLOSE_SLOT = CONTENT + 8;
    private static final int BACK_SLOT = CONTENT;

    private ShareManager manager;
    private PreviewMenu menu;
    private Player player;
    private InventoryView view;
    private Inventory top;
    private PreviewHolder holder;
    private PreviewGuard guard;
    private final List<Runnable> scheduled = new ArrayList<>();

    @BeforeAll
    static void initKey() {
        Plugin plugin = mock(Plugin.class);
        when(plugin.getName()).thenReturn("OberonEnder");
        PreviewItems.init(plugin);
    }

    @BeforeEach
    void setUp() {
        manager = mock(ShareManager.class);
        menu = mock(PreviewMenu.class);
        when(manager.menu()).thenReturn(menu);
        when(manager.logger()).thenReturn(Logger.getLogger("test"));

        ShareSnapshot snapshot = new ShareSnapshot("id", UUID.randomUUID(), "Owner", 3, new ItemStack[CONTENT], 0, 1_000, null);
        PreviewHolder parent = new PreviewHolder(snapshot, null, new ItemStack[CONTENT], "parent", true);
        holder = new PreviewHolder(snapshot, parent, new ItemStack[CONTENT], "title", true);
        holder.setButton(CLOSE_SLOT, PreviewHolder.Button.CLOSE);
        holder.setButton(BACK_SLOT, PreviewHolder.Button.BACK);

        player = mock(Player.class);
        top = mock(Inventory.class);
        when(top.getHolder()).thenReturn(holder);
        when(top.getSize()).thenReturn(TOP_SIZE);
        Inventory bottom = mock(Inventory.class);
        when(bottom.getSize()).thenReturn(36);

        view = mock(InventoryView.class);
        when(view.getTopInventory()).thenReturn(top);
        when(view.getBottomInventory()).thenReturn(bottom);
        when(view.getPlayer()).thenReturn(player);
        when(view.convertSlot(anyInt())).thenAnswer(inv -> inv.getArgument(0));
        when(player.getOpenInventory()).thenReturn(view);

        guard = new PreviewGuard(manager, (p, task) -> scheduled.add(task));
    }

    private InventoryClickEvent click(int rawSlot, ClickType type, InventoryAction action) {
        if (type == ClickType.NUMBER_KEY)
            return new InventoryClickEvent(view, InventoryType.SlotType.CONTAINER, rawSlot, type, action, 3);
        return new InventoryClickEvent(view, InventoryType.SlotType.CONTAINER, rawSlot, type, action);
    }

    @Test
    void everyClickInTheTopOrBottomInventoryIsCancelled() {
        int[] slots = {-999, -1, 0, 13, CONTENT - 1, CLOSE_SLOT - 1, TOP_SIZE, TOP_SIZE + 20, TOP_SIZE + 35};
        int checked = 0;
        for (int slot : slots) {
            for (ClickType type : ClickType.values()) {
                for (InventoryAction action : InventoryAction.values()) {
                    InventoryClickEvent event = click(slot, type, action);
                    guard.onClick(event);
                    assertTrue(event.isCancelled(), "not cancelled: slot " + slot + " " + type + " " + action);
                    assertEquals(Event.Result.DENY, event.getResult());
                    checked++;
                }
            }
        }
        assertTrue(checked > 500);
    }

    @Test
    void doubleClickCollectFromTheBottomInventoryIsCancelled() {
        // the classic: double-clicking a stack in your own inventory pulls matching items out of the top inventory
        InventoryClickEvent event = click(TOP_SIZE + 5, ClickType.DOUBLE_CLICK, InventoryAction.COLLECT_TO_CURSOR);
        guard.onClick(event);
        assertTrue(event.isCancelled());
    }

    @Test
    void shiftClickFromTheBottomInventoryIsCancelled() {
        InventoryClickEvent event = click(TOP_SIZE + 5, ClickType.SHIFT_LEFT, InventoryAction.MOVE_TO_OTHER_INVENTORY);
        guard.onClick(event);
        assertTrue(event.isCancelled());
    }

    @Test
    void clickUncancelledByAnotherPluginIsCancelledAgain() {
        InventoryClickEvent event = click(4, ClickType.LEFT, InventoryAction.PICKUP_ALL);
        guard.onClick(event);
        event.setCancelled(false);
        guard.onClickLate(event);
        assertTrue(event.isCancelled());
    }

    @Test
    void inventoryIsResentAfterACancelledClick() {
        guard.onClick(click(4, ClickType.LEFT, InventoryAction.PICKUP_ALL));
        assertFalse(scheduled.isEmpty());
        scheduled.forEach(Runnable::run);
        verify(player, atLeastOnce()).updateInventory();
    }

    @Test
    void dragIsCancelled() {
        Map<Integer, ItemStack> slots = new HashMap<>();
        slots.put(2, mock(ItemStack.class));
        slots.put(TOP_SIZE + 2, mock(ItemStack.class));
        InventoryDragEvent event = new InventoryDragEvent(view, null, mock(ItemStack.class), false, slots);
        guard.onDrag(event);
        assertTrue(event.isCancelled());

        event.setCancelled(false);
        guard.onDragLate(event);
        assertTrue(event.isCancelled());
    }

    @Test
    void creativeSlotIsCancelled() {
        InventoryCreativeEvent event = new InventoryCreativeEvent(view, InventoryType.SlotType.CONTAINER, 3, mock(ItemStack.class));
        guard.onCreative(event);
        assertTrue(event.isCancelled());
    }

    @Test
    void hoppersCannotMoveItemsInOrOut() {
        Inventory other = mock(Inventory.class);
        InventoryMoveItemEvent out = new InventoryMoveItemEvent(top, mock(ItemStack.class), other, true);
        guard.onMove(out);
        assertTrue(out.isCancelled());

        InventoryMoveItemEvent in = new InventoryMoveItemEvent(other, mock(ItemStack.class), top, false);
        guard.onMove(in);
        assertTrue(in.isCancelled());
    }

    @Test
    void closeButtonClosesTheInventoryOneTickLater() {
        guard.onClick(click(CLOSE_SLOT, ClickType.LEFT, InventoryAction.PICKUP_ALL));
        verify(player, never()).closeInventory();
        scheduled.forEach(Runnable::run);
        verify(player).closeInventory();
    }

    @Test
    void backButtonReopensTheParent() {
        guard.onClick(click(BACK_SLOT, ClickType.LEFT, InventoryAction.PICKUP_ALL));
        scheduled.forEach(Runnable::run);
        verify(menu).reopen(player, holder.getParent());
    }

    @Test
    void rightClickOnAContainerOpensItsContents() {
        when(menu.canOpenNested(eq(holder), any())).thenReturn(true);
        InventoryClickEvent event = click(5, ClickType.RIGHT, InventoryAction.PICKUP_HALF);
        guard.onClick(event);
        assertTrue(event.isCancelled());
        scheduled.forEach(Runnable::run);
        verify(menu).openNested(player, holder, 5);
    }

    @Test
    void leftClickOnAContainerDoesNotOpenIt() {
        when(menu.canOpenNested(eq(holder), any())).thenReturn(true);
        guard.onClick(click(5, ClickType.LEFT, InventoryAction.PICKUP_ALL));
        scheduled.forEach(Runnable::run);
        verify(menu, never()).openNested(any(), any(), anyInt());
    }

    @Test
    void clicksInOtherInventoriesAreLeftAlone() {
        when(top.getHolder()).thenReturn(null);
        InventoryClickEvent event = click(4, ClickType.LEFT, InventoryAction.PICKUP_ALL);
        guard.onClick(event);
        assertFalse(event.isCancelled());
    }

    // ---------------------------------------------------------------- leaked copies

    private static ItemStack item(boolean marked) {
        ItemStack item = mock(ItemStack.class);
        when(item.getType()).thenReturn(Material.DIAMOND);
        when(item.getAmount()).thenReturn(5);
        when(item.hasItemMeta()).thenReturn(true);
        ItemMeta meta = mock(ItemMeta.class);
        PersistentDataContainer pdc = mock(PersistentDataContainer.class);
        when(pdc.has(any(NamespacedKey.class), eq(PersistentDataType.BYTE))).thenReturn(marked);
        when(meta.getPersistentDataContainer()).thenReturn(pdc);
        when(item.getItemMeta()).thenReturn(meta);
        return item;
    }

    @Test
    void markedCopiesAreRemovedFromTheInventoryAndCursor() {
        when(top.getHolder()).thenReturn(null); // preview already closed
        when(player.isOnline()).thenReturn(true);
        when(player.getName()).thenReturn("Viewer");
        PlayerInventory inventory = mock(PlayerInventory.class);
        ItemStack[] contents = {item(false), item(true), null, item(true)};
        ItemStack cursor = item(true);
        when(inventory.getContents()).thenReturn(contents);
        when(player.getInventory()).thenReturn(inventory);
        when(player.getItemOnCursor()).thenReturn(cursor);

        int removed;
        try (var bukkit = mockStatic(org.bukkit.Bukkit.class)) {
            bukkit.when(org.bukkit.Bukkit::getOnlinePlayers).thenReturn(Collections.emptyList());
            removed = guard.purge(player);
        }

        assertEquals(15, removed);
        verify(inventory).setItem(1, null);
        verify(inventory).setItem(3, null);
        verify(inventory, never()).setItem(eq(0), any());
        verify(player).setItemOnCursor(null);
    }

    @Test
    void purgeDoesNothingWhileThePreviewIsStillOpen() {
        when(player.isOnline()).thenReturn(true);
        assertEquals(0, guard.purge(player));
        verify(player, never()).getInventory();
    }

    @Test
    void clickWithAMarkedItemInAnotherInventoryIsCancelled() {
        when(top.getHolder()).thenReturn(null);
        ItemStack marked = item(true);
        when(view.getItem(4)).thenReturn(marked);
        InventoryClickEvent event = click(4, ClickType.LEFT, InventoryAction.PICKUP_ALL);
        guard.onForeignClick(event);
        assertTrue(event.isCancelled());
    }
}
