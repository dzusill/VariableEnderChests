package me.saif.betterenderchests.share;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.*;

/**
 * Copies shown in a preview carry a hidden marker (a PersistentDataContainer entry the client never displays).
 * A marked item outside a preview means something leaked, and it is deleted on sight.
 */
public final class PreviewItems {

    private static volatile NamespacedKey key;

    private PreviewItems() {
    }

    public static void init(Plugin plugin) {
        key = new NamespacedKey(plugin, "preview_copy");
    }

    public static NamespacedKey key() {
        return key;
    }

    /**
     * @return a marked clone, or null for an empty slot
     */
    public static ItemStack markedCopy(ItemStack item) {
        if (isEmpty(item))
            return null;
        ItemStack copy = item.clone();
        mark(copy);
        return copy;
    }

    public static void mark(ItemStack item) {
        if (isEmpty(item) || key == null)
            return;
        ItemMeta meta = item.getItemMeta();
        if (meta == null)
            return;
        meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(meta);
    }

    public static boolean isMarked(ItemStack item) {
        if (isEmpty(item) || key == null || !item.hasItemMeta())
            return false;
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.getPersistentDataContainer().has(key, PersistentDataType.BYTE);
    }

    public static boolean isEmpty(ItemStack item) {
        return item == null || isAir(item.getType()) || item.getAmount() <= 0;
    }

    // Material#isAir goes through the registry; a plain comparison works everywhere (and in unit tests)
    public static boolean isAir(Material material) {
        return material == null || material == Material.AIR || material == Material.CAVE_AIR || material == Material.VOID_AIR;
    }

    public static int countItems(ItemStack[] items) {
        int total = 0;
        for (ItemStack item : items) {
            if (!isEmpty(item))
                total += item.getAmount();
        }
        return total;
    }

    public static int countStacks(ItemStack[] items) {
        int stacks = 0;
        for (ItemStack item : items) {
            if (!isEmpty(item))
                stacks++;
        }
        return stacks;
    }

    /**
     * Totals per material, largest first; ties keep the order in which the material first appears in the chest.
     */
    public static List<Map.Entry<Material, Integer>> totalsByMaterial(ItemStack[] items) {
        Map<Material, Integer> totals = new LinkedHashMap<>();
        for (ItemStack item : items) {
            if (!isEmpty(item))
                totals.merge(item.getType(), item.getAmount(), Integer::sum);
        }
        List<Map.Entry<Material, Integer>> list = new ArrayList<>(totals.entrySet());
        list.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
        return list;
    }

    /**
     * DIAMOND_BLOCK -> Diamond Block
     */
    public static String prettyName(Material material) {
        String[] words = material.name().toLowerCase(Locale.ROOT).split("_");
        StringBuilder builder = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty())
                continue;
            if (builder.length() > 0)
                builder.append(' ');
            builder.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return builder.toString();
    }

    /**
     * 0..59 -> seconds key, otherwise minutes + seconds.
     */
    public static long[] minutesSeconds(long millis) {
        long totalSeconds = Math.max(0, (millis + 999) / 1000);
        return new long[]{totalSeconds / 60, totalSeconds % 60};
    }
}
