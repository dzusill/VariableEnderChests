package me.saif.betterenderchests.lang.inventory;

import me.saif.betterenderchests.OberonEnder;
import me.saif.betterenderchests.enderchest.EnderChest;
import me.saif.betterenderchests.lang.locale.Locale;
import me.saif.betterenderchests.utils.FoliaScheduler;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.InventoryHolder;

import java.util.Map;

public class InventoryNameListener_1_20 implements Listener {

    private final OberonEnder plugin;

    public InventoryNameListener_1_20(OberonEnder plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    private void onInvOpen(InventoryOpenEvent event) {
        if (event.getInventory().getHolder() == null)
            return;

        InventoryHolder holder = event.getInventory().getHolder();
        if (!(holder instanceof EnderChest) && !(holder instanceof EnderChest.EnderChestRetreiver))
            return;

        String originalTitle = event.getView().getOriginalTitle();

        Map.Entry<String, Integer> ownerSizePair = InvMultilangCommons.parseInventoryName(originalTitle);

        if (ownerSizePair == null)
            return;

        Locale loc = plugin.getPlayerLocaleFinder().getLocale(((Player) event.getPlayer()));

        String newName;

        if (ownerSizePair.getValue() == -1) {
            newName = loc.getSingleFormattedMessage(InvMultilangCommons.RETRIEVAL_NAME, InvMultilangCommons.PLAYER_NAME_PLACEHOLDER.getResult(ownerSizePair.getKey()));
        } else {
            newName = loc.getSingleFormattedMessage(InvMultilangCommons.SIZE_NAME_MAP.get(ownerSizePair.getValue()), InvMultilangCommons.PLAYER_NAME_PLACEHOLDER.getResult(ownerSizePair.getKey()));
        }

        // Paper: the parsed title goes into the open packet itself, and nothing else is sent. Re-sending it a tick
        // later with setTitle (as before) made the client draw two different titles on every open.
        if (OberonEnder.isPaper() && PaperTitle.apply(event, newName))
            return;

        // Spigot: the window opens with the internal name, so it is renamed right after it opened.
        FoliaScheduler.runEntity(this.plugin, event.getPlayer(), () -> event.getView().setTitle(newName), null);
    }


}
