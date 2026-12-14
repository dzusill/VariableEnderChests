package me.saif.betterenderchests.command.commands;

import me.saif.betterenderchests.command.PluginCommand;
import me.saif.betterenderchests.lang.MessageKey;
import me.saif.betterenderchests.lang.placeholder.PlaceholderResult;
import me.saif.betterenderchests.share.ShareManager;
import me.saif.betterenderchests.share.ShareSnapshot;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

import java.util.*;

/**
 * /ecshare                  share your ender chest with everybody (a clickable chat message)
 * /ecshare &lt;player&gt;         share it with one player
 * /ecshare view &lt;id&gt;        open a share (what the clickable text runs)
 * /ecshare revoke [player]  remove your (or, as admin, someone's) active shares
 * /ecshare list             admin: every active share
 */
public class EcShareCommand extends PluginCommand {

    private final ShareManager manager;

    public EcShareCommand(ShareManager manager, String name, List<String> aliases) {
        super(name, aliases.toArray(new String[0]));
        this.manager = manager;
    }

    @Override
    public void onCommand(CommandSender sender, String alias, String[] args) {
        String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);

        switch (sub) {
            case "view":
                if (sender instanceof Player)
                    manager.openPreview((Player) sender, args.length > 1 ? args[1] : null);
                else
                    manager.send(sender, MessageKey.COMMAND_PLAYER_ONLY);
                return;
            case "revoke":
                revoke(sender, args);
                return;
            case "list":
                list(sender);
                return;
            case "help":
                usage(sender, alias);
                return;
            case "":
                sharePublic(sender, alias);
                return;
            default:
                sharePrivate(sender, args[0]);
        }
    }

    private void sharePublic(CommandSender sender, String alias) {
        if (!(sender instanceof Player)) {
            usage(sender, alias);
            return;
        }
        Player player = (Player) sender;
        if (!manager.settings().publicBroadcast) {
            manager.deny(player, MessageKey.SHARE_BROADCAST_DISABLED, PlaceholderResult.of("<command>", alias));
            return;
        }
        ShareSnapshot snapshot = manager.createShare(player, null);
        if (snapshot != null)
            manager.broadcast(snapshot);
    }

    private void sharePrivate(CommandSender sender, String targetName) {
        if (!(sender instanceof Player)) {
            manager.send(sender, MessageKey.COMMAND_PLAYER_ONLY);
            return;
        }
        Player player = (Player) sender;
        if (!player.hasPermission(ShareManager.PERMISSION_PRIVATE)) {
            manager.deny(player, MessageKey.SHARE_NO_PERMISSION_PRIVATE);
            return;
        }
        Player target = Bukkit.getPlayerExact(targetName);
        if (target == null || !player.canSee(target)) {
            manager.deny(player, MessageKey.SHARE_PLAYER_OFFLINE, PlaceholderResult.of("<player>", targetName));
            return;
        }
        if (target.equals(player)) {
            manager.deny(player, MessageKey.SHARE_SELF);
            return;
        }
        ShareSnapshot snapshot = manager.createShare(player, target);
        if (snapshot != null)
            manager.sendPrivate(snapshot, player, target);
    }

    private void revoke(CommandSender sender, String[] args) {
        if (args.length < 2) {
            if (!(sender instanceof Player)) {
                manager.send(sender, MessageKey.COMMAND_PLAYER_ONLY);
                return;
            }
            int count = manager.service().revoke(((Player) sender).getUniqueId());
            manager.send(sender, MessageKey.SHARE_REVOKED, PlaceholderResult.of("<count>", String.valueOf(count)));
            return;
        }
        if (!sender.hasPermission(ShareManager.PERMISSION_ADMIN)) {
            manager.deny(sender, MessageKey.SHARE_NO_PERMISSION_ADMIN);
            return;
        }
        UUID owner = null;
        String name = args[1];
        for (ShareSnapshot snapshot : manager.service().active()) {
            if (snapshot.getOwnerName().equalsIgnoreCase(name)) {
                owner = snapshot.getOwnerId();
                name = snapshot.getOwnerName();
                break;
            }
        }
        if (owner == null) {
            Player online = Bukkit.getPlayerExact(name);
            if (online != null)
                owner = online.getUniqueId();
        }
        int count = owner == null ? 0 : manager.service().revoke(owner);
        manager.send(sender, MessageKey.SHARE_REVOKED_OTHER,
                PlaceholderResult.of("<count>", String.valueOf(count)), PlaceholderResult.of("<player>", name));
    }

    private void list(CommandSender sender) {
        if (!sender.hasPermission(ShareManager.PERMISSION_ADMIN)) {
            manager.deny(sender, MessageKey.SHARE_NO_PERMISSION_ADMIN);
            return;
        }
        List<ShareSnapshot> active = manager.service().active();
        if (active.isEmpty()) {
            manager.send(sender, MessageKey.SHARE_LIST_EMPTY);
            return;
        }
        manager.send(sender, MessageKey.SHARE_LIST_HEADER, PlaceholderResult.of("<count>", String.valueOf(active.size())));
        long now = manager.service().now();
        for (ShareSnapshot snapshot : active) {
            String type;
            if (snapshot.isPrivate()) {
                OfflinePlayer target = Bukkit.getOfflinePlayer(snapshot.getOnlyViewer());
                String targetName = target.getName() == null ? snapshot.getOnlyViewer().toString() : target.getName();
                type = String.join(" ", manager.message(sender, MessageKey.SHARE_LIST_PRIVATE, PlaceholderResult.of("<target>", targetName)));
            } else {
                type = String.join(" ", manager.message(sender, MessageKey.SHARE_LIST_PUBLIC));
            }
            manager.send(sender, MessageKey.SHARE_LIST_ENTRY,
                    PlaceholderResult.of("<player>", snapshot.getOwnerName()),
                    PlaceholderResult.of("<id>", snapshot.getId()),
                    PlaceholderResult.of("<type>", type),
                    PlaceholderResult.of("<time>", manager.formatTime(sender, snapshot.getExpiresAt() - now)));
        }
    }

    private void usage(CommandSender sender, String alias) {
        PlaceholderResult command = PlaceholderResult.of("<command>", alias);
        manager.send(sender, MessageKey.SHARE_USAGE, command);
        if (sender.hasPermission(ShareManager.PERMISSION_ADMIN))
            manager.send(sender, MessageKey.SHARE_USAGE_ADMIN, command);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, String alias, String[] args) {
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            options.add("revoke");
            options.add("help");
            if (sender.hasPermission(ShareManager.PERMISSION_ADMIN))
                options.add("list");
            if (sender.hasPermission(ShareManager.PERMISSION_PRIVATE)) {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (player.equals(sender))
                        continue;
                    if (sender instanceof Player && !((Player) sender).canSee(player))
                        continue;
                    options.add(player.getName());
                }
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("revoke") && sender.hasPermission(ShareManager.PERMISSION_ADMIN)) {
            for (ShareSnapshot snapshot : manager.service().active())
                if (!options.contains(snapshot.getOwnerName()))
                    options.add(snapshot.getOwnerName());
        } else {
            return Collections.emptyList();
        }
        return StringUtil.copyPartialMatches(args[args.length - 1], options, new ArrayList<>());
    }
}
