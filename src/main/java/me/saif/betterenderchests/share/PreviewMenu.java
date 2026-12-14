package me.saif.betterenderchests.share;

import me.saif.betterenderchests.lang.MessageKey;
import me.saif.betterenderchests.lang.placeholder.PlaceholderResult;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.BlockState;
import org.bukkit.block.ShulkerBox;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Builds the preview inventories. Everything in them is a marked copy; the owner's chest is never referenced.
 */
public final class PreviewMenu {

    private static final int MAX_NESTED_CONTENT = 45;

    private final ShareManager manager;

    PreviewMenu(ShareManager manager) {
        this.manager = manager;
    }

    public void open(Player viewer, ShareSnapshot snapshot) {
        ShareSettings st = manager.settings();
        ItemStack[] items = snapshot.getItems();
        boolean controlRow = st.controlRow && snapshot.getRows() < 6;
        String title = single(viewer, MessageKey.SHARE_GUI_TITLE,
                PlaceholderResult.of("<player>", snapshot.getOwnerName()),
                PlaceholderResult.of("<items>", String.valueOf(PreviewItems.countItems(items))),
                PlaceholderResult.of("<rows>", String.valueOf(snapshot.getRows())));
        viewer.openInventory(build(viewer, new PreviewHolder(snapshot, null, items, title, controlRow)));
    }

    /**
     * Opens the contents of the shulker box or bundle in {@code slot} of an open preview.
     *
     * @return false when that slot holds nothing that can be opened
     */
    public boolean openNested(Player viewer, PreviewHolder parent, int slot) {
        ItemStack container = parent.contentAt(slot);
        if (!canOpenNested(parent, container))
            return false;
        ItemStack[] inside = containedItems(container);
        if (inside == null)
            return false;

        int size = Math.min(MAX_NESTED_CONTENT, Math.max(9, ((inside.length + 8) / 9) * 9));
        ItemStack[] content = new ItemStack[size];
        for (int i = 0; i < size && i < inside.length; i++)
            content[i] = PreviewItems.markedCopy(inside[i]);

        String title = single(viewer, MessageKey.SHARE_GUI_NESTED_TITLE,
                PlaceholderResult.of("<item>", itemName(container)),
                PlaceholderResult.of("<player>", parent.getSnapshot().getOwnerName()));
        // nested views always get the control row: the Back button lives there
        viewer.openInventory(build(viewer, new PreviewHolder(parent.getSnapshot(), parent, content, title, true)));
        return true;
    }

    /**
     * Shows a view again (the Back button). It keeps its own copies, nothing is read from the owner's chest.
     */
    public void reopen(Player viewer, PreviewHolder holder) {
        viewer.openInventory(build(viewer, holder.copy()));
    }

    public boolean canOpenNested(PreviewHolder holder, ItemStack item) {
        if (PreviewItems.isEmpty(item) || holder.getDepth() >= manager.settings().nestedMaxDepth)
            return false;
        return containedItems(item) != null;
    }

    /**
     * The items inside a shulker box or bundle (if that kind is enabled), null otherwise.
     */
    ItemStack[] containedItems(ItemStack item) {
        if (PreviewItems.isEmpty(item) || !item.hasItemMeta())
            return null;
        ShareSettings st = manager.settings();
        ItemMeta meta = item.getItemMeta();

        if (st.nestedShulkers && Tag.SHULKER_BOXES.isTagged(item.getType()) && meta instanceof BlockStateMeta) {
            BlockStateMeta stateMeta = (BlockStateMeta) meta;
            if (!stateMeta.hasBlockState())
                return null;
            BlockState state = stateMeta.getBlockState();
            if (!(state instanceof ShulkerBox))
                return null;
            ItemStack[] contents = ((ShulkerBox) state).getInventory().getContents();
            return PreviewItems.countStacks(contents) == 0 ? null : contents;
        }

        if (st.nestedBundles && meta instanceof BundleMeta) {
            BundleMeta bundle = (BundleMeta) meta;
            if (!bundle.hasItems())
                return null;
            return bundle.getItems().toArray(new ItemStack[0]);
        }
        return null;
    }

    private Inventory build(Player viewer, PreviewHolder holder) {
        ShareSettings st = manager.settings();
        int contentSize = holder.contentSize();
        boolean controlRow = holder.hasControlRow();
        int size = contentSize + (controlRow ? 9 : 0);
        Inventory inventory = Bukkit.createInventory(holder, size, ShareText.legacy(holder.title()));
        holder.setInventory(inventory);

        List<String> hint = lines(viewer, MessageKey.SHARE_GUI_NESTED_HINT);
        for (int slot = 0; slot < contentSize; slot++) {
            ItemStack item = holder.contentAt(slot);
            if (PreviewItems.isEmpty(item))
                continue;
            ItemStack shown = item.clone();
            if (!hint.isEmpty() && canOpenNested(holder, item))
                appendLore(shown, hint);
            inventory.setItem(slot, shown);
        }

        if (!controlRow)
            return inventory;

        ItemStack filler = PreviewItems.isAir(st.filler) ? null : button(st.filler, lines(viewer, MessageKey.SHARE_GUI_FILLER_NAME), List.of());
        for (int i = 0; i < 9; i++)
            inventory.setItem(contentSize + i, filler);

        if (st.infoEnabled)
            inventory.setItem(contentSize + st.infoSlot, infoItem(viewer, holder.getSnapshot()));

        if (st.closeEnabled) {
            inventory.setItem(contentSize + st.closeSlot, button(st.closeMaterial,
                    lines(viewer, MessageKey.SHARE_GUI_CLOSE_NAME), lines(viewer, MessageKey.SHARE_GUI_CLOSE_LORE)));
            holder.setButton(contentSize + st.closeSlot, PreviewHolder.Button.CLOSE);
        }

        if (holder.getParent() != null) {
            inventory.setItem(contentSize + st.backSlot, button(st.backMaterial,
                    lines(viewer, MessageKey.SHARE_GUI_BACK_NAME), lines(viewer, MessageKey.SHARE_GUI_BACK_LORE)));
            holder.setButton(contentSize + st.backSlot, PreviewHolder.Button.BACK);
        }
        return inventory;
    }

    private ItemStack infoItem(Player viewer, ShareSnapshot snapshot) {
        ShareSettings st = manager.settings();
        ItemStack[] items = snapshot.getItems();
        long now = manager.service().now();
        PlaceholderResult[] placeholders = {
                PlaceholderResult.of("<player>", snapshot.getOwnerName()),
                PlaceholderResult.of("<items>", String.valueOf(PreviewItems.countItems(items))),
                PlaceholderResult.of("<stacks>", String.valueOf(PreviewItems.countStacks(items))),
                PlaceholderResult.of("<rows>", String.valueOf(snapshot.getRows())),
                PlaceholderResult.of("<age>", manager.formatTime(viewer, now - snapshot.getCreatedAt())),
                PlaceholderResult.of("<time>", manager.formatTime(viewer, snapshot.getExpiresAt() - now))
        };
        ItemStack info = button(st.infoMaterial,
                Arrays.asList(manager.message(viewer, MessageKey.SHARE_GUI_INFO_NAME, placeholders)),
                Arrays.asList(manager.message(viewer, MessageKey.SHARE_GUI_INFO_LORE, placeholders)));
        if (info.getItemMeta() instanceof SkullMeta) {
            SkullMeta skull = (SkullMeta) info.getItemMeta();
            skull.setOwningPlayer(Bukkit.getOfflinePlayer(snapshot.getOwnerId()));
            info.setItemMeta(skull);
        }
        return info;
    }

    private static ItemStack button(Material material, List<String> name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null)
            return item;
        meta.displayName(ShareText.itemText(String.join(" ", name)));
        List<Component> loreComponents = new ArrayList<>();
        if (!ShareManager.isBlank(lore.toArray(new String[0]))) {
            for (String line : lore)
                loreComponents.add(ShareText.itemText(line));
        }
        meta.lore(loreComponents.isEmpty() ? null : loreComponents);
        meta.addItemFlags(ItemFlag.values());
        item.setItemMeta(meta);
        PreviewItems.mark(item);
        return item;
    }

    private static void appendLore(ItemStack item, List<String> extra) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null)
            return;
        List<Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
        for (String line : extra)
            lore.add(ShareText.itemText(line));
        meta.lore(lore);
        item.setItemMeta(meta);
    }

    static String itemName(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.hasDisplayName() && meta.displayName() != null)
            return ShareText.toLegacy(meta.displayName());
        return PreviewItems.prettyName(item.getType());
    }

    /**
     * The lines of a message, or an empty list when every line is empty (turned off).
     */
    private List<String> lines(Player viewer, MessageKey key, PlaceholderResult... placeholders) {
        String[] lines = manager.message(viewer, key, placeholders);
        return ShareManager.isBlank(lines) && key != MessageKey.SHARE_GUI_FILLER_NAME ? List.of() : Arrays.asList(lines);
    }

    private String single(Player viewer, MessageKey key, PlaceholderResult... placeholders) {
        return String.join(" ", manager.message(viewer, key, placeholders));
    }
}
