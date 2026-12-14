package me.saif.betterenderchests.share;

import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A frozen copy of an ender chest taken when its owner shared it. It never points at the live chest: the items are
 * clones made at share time, so nothing a viewer does can reach the owner's real items.
 */
public final class ShareSnapshot {

    private final String id;
    private final UUID ownerId;
    private final String ownerName;
    private final int rows;
    private final ItemStack[] items;
    private final long createdAt;
    private final long expiresAt;
    private final UUID onlyViewer;
    private final Set<UUID> notifiedViewers = Collections.newSetFromMap(new ConcurrentHashMap<>());

    /**
     * @param items      already cloned items, exactly {@code rows * 9} long
     * @param onlyViewer the one player allowed to open it (a private share), or null for everybody
     */
    public ShareSnapshot(String id, UUID ownerId, String ownerName, int rows, ItemStack[] items,
                         long createdAt, long expiresAt, UUID onlyViewer) {
        this.id = id;
        this.ownerId = ownerId;
        this.ownerName = ownerName;
        this.rows = rows;
        this.items = Arrays.copyOf(items, rows * 9);
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.onlyViewer = onlyViewer;
    }

    public String getId() {
        return id;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public int getRows() {
        return rows;
    }

    /**
     * The stored copies. Callers put them into a Bukkit inventory, which copies them again, and must not change them.
     */
    public ItemStack[] getItems() {
        return Arrays.copyOf(items, items.length);
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getExpiresAt() {
        return expiresAt;
    }

    public boolean isExpired(long now) {
        return now >= expiresAt;
    }

    public UUID getOnlyViewer() {
        return onlyViewer;
    }

    public boolean isPrivate() {
        return onlyViewer != null;
    }

    /**
     * Whether this player may open the share. The owner always may; a private share only lets its one target in.
     */
    public boolean canView(UUID viewer, boolean admin) {
        if (admin || viewer.equals(ownerId))
            return true;
        return onlyViewer == null || onlyViewer.equals(viewer);
    }

    /**
     * @return true the first time this viewer opens the share, so the owner is told only once per viewer
     */
    public boolean markNotified(UUID viewer) {
        return notifiedViewers.add(viewer);
    }
}
