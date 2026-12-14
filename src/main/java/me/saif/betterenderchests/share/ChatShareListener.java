package me.saif.betterenderchests.share;

import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import me.saif.betterenderchests.lang.MessageKey;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.util.regex.Pattern;

/**
 * Turns {@code :ec:} in a chat message into the clickable ender chest preview.
 * <p>
 * Runs at MONITOR so the message is final: a message another plugin blocked (OberonChat filter, ChatLocker, mutes)
 * never creates a share. The chat format plugin (EssentialsChat on Oberon) flattens the message to legacy text,
 * which would drop hover and click, so instead of editing {@code event.message()} this wraps the renderer that
 * plugin installed and swaps the token in the finished line, per viewer and in the viewer's language.
 */
public final class ChatShareListener implements Listener {

    private final ShareManager manager;

    public ChatShareListener(ShareManager manager) {
        this.manager = manager;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        ShareSettings st = manager.settings();
        Pattern pattern = manager.tokenPattern();
        if (!st.enabled || !st.chatEnabled || pattern == null)
            return;

        String plain = PlainTextComponentSerializer.plainText().serialize(event.message());
        if (!ShareText.containsToken(plain, st.chatTokens))
            return;

        Player player = event.getPlayer();
        // without the permission the token simply stays plain text
        if (!player.hasPermission(ShareManager.PERMISSION_SHARE))
            return;

        ShareSnapshot snapshot = event.isAsynchronous()
                ? manager.callOnOwnerThread(player, () -> manager.createShare(player, null))
                : manager.createShare(player, null);
        if (snapshot == null)
            return;

        int times = st.maxTokensPerMessage;
        ChatRenderer original = event.renderer();
        event.renderer((source, displayName, message, viewer) -> {
            Component rendered = original.render(source, displayName, message, viewer);
            Component button = manager.button(sender(viewer), snapshot, MessageKey.SHARE_CHAT_TOKEN);
            return ShareText.replaceTokens(rendered, pattern, times, button);
        });
    }

    private static CommandSender sender(Audience viewer) {
        return viewer instanceof CommandSender ? (CommandSender) viewer : Bukkit.getConsoleSender();
    }
}
