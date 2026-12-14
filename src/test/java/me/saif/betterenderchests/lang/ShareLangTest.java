package me.saif.betterenderchests.lang;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Every share message must be in the bundled english.yml (owners edit that file) and parse through Bukkit's YAML.
 */
class ShareLangTest {

    @Test
    void everyShareKeyIsInEnglishYml() {
        YamlConfiguration english = YamlConfiguration.loadConfiguration(new InputStreamReader(
                Objects.requireNonNull(getClass().getResourceAsStream("/lang/english.yml")), StandardCharsets.UTF_8));
        int checked = 0;
        for (MessageKey key : MessageKey.values()) {
            if (!key.name().startsWith("SHARE_"))
                continue;
            assertTrue(english.isString(key.getPath()) || english.isList(key.getPath()), "missing in english.yml: " + key.getPath());
            checked++;
        }
        assertTrue(checked >= 40);
    }

    @Test
    void hoverHasTheTopItemsLineAndButtonMessagesHaveTheButton() {
        YamlConfiguration english = YamlConfiguration.loadConfiguration(new InputStreamReader(
                Objects.requireNonNull(getClass().getResourceAsStream("/lang/english.yml")), StandardCharsets.UTF_8));
        assertTrue(english.getStringList(MessageKey.SHARE_HOVER.getPath()).contains("<top-items>"));
        for (MessageKey key : new MessageKey[]{MessageKey.SHARE_BROADCAST, MessageKey.SHARE_PRIVATE_SENT, MessageKey.SHARE_PRIVATE_RECEIVED})
            assertTrue(english.getString(key.getPath()).contains("<button>"), key.getPath());
    }
}
