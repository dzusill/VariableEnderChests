package me.saif.betterenderchests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.InputStream;
import org.bukkit.plugin.PluginDescriptionFile;
import org.junit.jupiter.api.Test;

/** Paper refuses to load the jar at all when plugin.yml is not valid YAML. */
class PluginYmlTest {

    @Test
    void pluginYmlParsesWithBukkitsLoader() throws Exception {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("plugin.yml")) {
            assertNotNull(in, "plugin.yml missing from the test classpath");
            PluginDescriptionFile description = new PluginDescriptionFile(in);
            assertEquals("OberonEnder", description.getName());
            assertNotNull(description.getPermissions());
        }
    }
}
