package me.saif.betterenderchests.share;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PreviewItemsTest {

    private static ItemStack stack(Material material, int amount) {
        ItemStack item = mock(ItemStack.class);
        when(item.getType()).thenReturn(material);
        when(item.getAmount()).thenReturn(amount);
        return item;
    }

    private final ItemStack[] chest = {
            stack(Material.DIAMOND, 10), null, stack(Material.STONE, 64), stack(Material.DIAMOND, 5),
            stack(Material.AIR, 1), stack(Material.ELYTRA, 1)
    };

    @Test
    void countsItemsAndStacksIgnoringEmptySlots() {
        assertEquals(80, PreviewItems.countItems(chest));
        assertEquals(4, PreviewItems.countStacks(chest));
    }

    @Test
    void totalsAreGroupedByMaterialLargestFirst() {
        List<Map.Entry<Material, Integer>> totals = PreviewItems.totalsByMaterial(chest);
        assertEquals(3, totals.size());
        assertEquals(Material.STONE, totals.get(0).getKey());
        assertEquals(64, totals.get(0).getValue());
        assertEquals(Material.DIAMOND, totals.get(1).getKey());
        assertEquals(15, totals.get(1).getValue());
        assertEquals(Material.ELYTRA, totals.get(2).getKey());
    }

    @Test
    void prettyNames() {
        assertEquals("Diamond Block", PreviewItems.prettyName(Material.DIAMOND_BLOCK));
        assertEquals("Elytra", PreviewItems.prettyName(Material.ELYTRA));
    }

    @Test
    void timeSplitsIntoMinutesAndSecondsRoundingUp() {
        assertArrayEquals(new long[]{0, 0}, PreviewItems.minutesSeconds(0));
        assertArrayEquals(new long[]{0, 1}, PreviewItems.minutesSeconds(1));
        assertArrayEquals(new long[]{0, 59}, PreviewItems.minutesSeconds(59_000));
        assertArrayEquals(new long[]{10, 0}, PreviewItems.minutesSeconds(600_000));
        assertArrayEquals(new long[]{1, 30}, PreviewItems.minutesSeconds(89_500));
        assertArrayEquals(new long[]{0, 0}, PreviewItems.minutesSeconds(-5_000));
    }

    @Test
    void blankMessagesAreRecognised() {
        assertTrue(ShareManager.isBlank(new String[]{""}));
        assertTrue(ShareManager.isBlank(new String[]{"  ", ""}));
        assertFalse(ShareManager.isBlank(new String[]{"", "x"}));
    }
}
