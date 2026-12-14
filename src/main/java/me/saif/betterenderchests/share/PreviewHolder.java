package me.saif.betterenderchests.share;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Marks an inventory as a read-only preview. Every click and drag while one is open on top is cancelled
 * ({@link PreviewGuard}). One holder per opened view; a shulker or bundle opened from it keeps it as parent.
 */
public final class PreviewHolder implements InventoryHolder {

    public enum Button {
        CLOSE, BACK
    }

    private final ShareSnapshot snapshot;
    private final PreviewHolder parent;
    private final int depth;
    private final ItemStack[] content;
    private final String title;
    private final boolean controlRow;
    private final Map<Integer, Button> buttons = new HashMap<>();
    private Inventory inventory;

    PreviewHolder(ShareSnapshot snapshot, PreviewHolder parent, ItemStack[] content, String title, boolean controlRow) {
        this.snapshot = snapshot;
        this.parent = parent;
        this.depth = parent == null ? 0 : parent.depth + 1;
        this.content = Arrays.copyOf(content, content.length);
        this.title = title;
        this.controlRow = controlRow;
    }

    /**
     * A fresh holder showing the same view again (inventories are not reused after they were closed).
     */
    PreviewHolder copy() {
        return new PreviewHolder(snapshot, parent, content, title, controlRow);
    }

    String title() {
        return title;
    }

    boolean hasControlRow() {
        return controlRow;
    }

    void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    void setButton(int slot, Button button) {
        buttons.put(slot, button);
    }

    public Button buttonAt(int slot) {
        return buttons.get(slot);
    }

    /**
     * The (marked) item shown in a content slot, or null for a control-row slot or an empty slot.
     */
    public ItemStack contentAt(int slot) {
        if (slot < 0 || slot >= content.length)
            return null;
        return content[slot];
    }

    public int contentSize() {
        return content.length;
    }

    public ShareSnapshot getSnapshot() {
        return snapshot;
    }

    public PreviewHolder getParent() {
        return parent;
    }

    public int getDepth() {
        return depth;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
