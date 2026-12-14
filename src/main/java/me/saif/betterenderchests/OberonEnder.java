package me.saif.betterenderchests;

import com.google.common.collect.Lists;
import de.tr7zw.changeme.nbtapi.utils.MinecraftVersion;
import me.saif.betterenderchests.command.CommandManager;
import me.saif.betterenderchests.command.commands.*;
import me.saif.betterenderchests.converters.ConverterManager;
import me.saif.betterenderchests.data.*;
import me.saif.betterenderchests.data.database.MySQLDatabase;
import me.saif.betterenderchests.data.database.SQLDatabase;
import me.saif.betterenderchests.data.database.SQLiteDatabase;
import me.saif.betterenderchests.enderchest.EnderChestClickListener;
import me.saif.betterenderchests.enderchest.EnderChestManager;
import me.saif.betterenderchests.enderchest.EnderChestRetrieverClickListener;
import me.saif.betterenderchests.hooks.ChestSortHook;
import me.saif.betterenderchests.hooks.InteractiveChatHook;
import me.saif.betterenderchests.hooks.PAPIEnderChestHook;
import me.saif.betterenderchests.hooks.ShowItemHook;
import me.saif.betterenderchests.lang.Messenger;
import me.saif.betterenderchests.lang.inventory.InventoryNameListener_1_20;
import me.saif.betterenderchests.lang.inventory.PacketModifier;
import me.saif.betterenderchests.lang.inventory.impl.OpenEnderchestPacketModifier_1_12_Below;
import me.saif.betterenderchests.lang.inventory.impl.OpenEnderchestPacketModifier_1_16_Below;
import me.saif.betterenderchests.lang.inventory.impl.OpenEnderchestPacketModifier_1_19_Below;
import me.saif.betterenderchests.lang.inventory.packetinterceptor.PacketInterceptor;
import me.saif.betterenderchests.lang.locale.LocaleLoader;
import me.saif.betterenderchests.lang.locale.PlayerLocaleFinder;
import me.saif.betterenderchests.share.ChatShareListener;
import me.saif.betterenderchests.share.PreviewGuard;
import me.saif.betterenderchests.share.ShareManager;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class OberonEnder extends JavaPlugin {

    private static OberonEnderAPI API;
    private static final boolean paper;

    static {
        boolean temp;
        try {
            Bukkit.getServer().spigot().getClass().getMethod("getPaperConfig");
            temp = true;
        } catch (NoSuchMethodException e) {
            temp = false;
        }
        paper = temp;
    }

    public static boolean isPaper() {
        return paper;
    }

    public static OberonEnderAPI getAPI() {
        return API;
    }

    private DataManager dataManager;
    private EnderChestManager enderChestManager;
    private ConverterManager converterManager;
    private LocaleLoader localeLoader;
    private Messenger messenger;
    private PlayerLocaleFinder playerLocaleFinder;
    private SQLDatabase database;
    private PacketInterceptor packetInterceptor;
    private CommandManager commandManager;
    private PAPIEnderChestHook enderChestHook;
    private ShareManager shareManager;
    private volatile Set<String> disabledWorlds;

    @Override
    public void onEnable() {
        API = new OberonEnderAPI(this);
        this.saveDefaultConfig();

        new ConfigUpdater(this);

        this.localeLoader = new LocaleLoader(this);
        this.playerLocaleFinder = new PlayerLocaleFinder(this);

        if (!MinecraftVersion.isNewerThan(MinecraftVersion.MC1_19_R3)) {
            PacketModifier packetModifier;

            if (!MinecraftVersion.isNewerThan(MinecraftVersion.MC1_12_R1))
                packetModifier = new OpenEnderchestPacketModifier_1_12_Below(this.playerLocaleFinder);
            else if (!MinecraftVersion.isNewerThan(MinecraftVersion.MC1_16_R3))
                packetModifier = new OpenEnderchestPacketModifier_1_16_Below(this.playerLocaleFinder);
            else
                packetModifier = new OpenEnderchestPacketModifier_1_19_Below(this.playerLocaleFinder);

            this.packetInterceptor = new PacketInterceptor(this, packetModifier);
        } else {
            Bukkit.getPluginManager().registerEvents(new InventoryNameListener_1_20(this), this);
        }

        this.messenger = new Messenger(this.localeLoader, this.playerLocaleFinder);

        try {
            setupDataManager();
        } catch (SQLException e) {
            e.printStackTrace();
            this.getLogger().severe("Could not connect to the database. Disabling plugin");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        setupEnderChestManager();
        setupShare();
        setupCommands();
        setupHooks();
        loadDisabledWorlds();
    }

    private void setupDataManager() throws SQLException {
        if (getConfig().getBoolean("database.mysql", false)) {
            this.database = new MySQLDatabase(
                    getConfig().getString("database.host"),
                    getConfig().getInt("database.port"),
                    getConfig().getString("database.database"),
                    getConfig().getString("database.username"),
                    getConfig().getString("database.password"));
            this.dataManager = new MySQLDataManager((MySQLDatabase) this.database);
        } else {
            this.database = new SQLiteDatabase(this.getDataFolder(), "data.db");
            this.dataManager = new SQLiteDataManager((SQLiteDatabase) this.database);
        }
        this.dataManager.init();
    }

    public SQLDatabase getSQLDatabase() {
        return database;
    }

    private void setupEnderChestManager() {
        this.enderChestManager = new EnderChestManager(this);
        Bukkit.getPluginManager().registerEvents(this.enderChestManager, this);
        Bukkit.getPluginManager().registerEvents(new EnderChestClickListener(this), this);
        Bukkit.getPluginManager().registerEvents(new EnderChestRetrieverClickListener(this), this);

        this.converterManager = new ConverterManager(this);
    }

    private void setupCommands() {
        this.commandManager = new CommandManager(this);

        this.commandManager.registerCommand(new ClearEnderChestCommand(this));
        this.commandManager.registerCommand(new ConversionCommand(this));
        this.commandManager.registerCommand(new EnderChestDebugCommand(this));
        this.commandManager.registerCommand(new ReloadCommand(this));
        this.commandManager.registerCommand(new RetrieveEnderContentsCommand(this, "retrieveender", Lists.newArrayList()));

        List<String> aliases = this.getConfig().getStringList("open-enderchest-commands");

        String cmdName = aliases.isEmpty() ? "enderchest" : aliases.remove(0);

        this.commandManager.registerCommand(new EnderChestCommand(this, cmdName, aliases));

        if (this.shareManager != null) {
            String shareName = this.shareManager.settings().commandName;
            this.commandManager.registerCommand(new EcShareCommand(this.shareManager, shareName, this.shareManager.settings().commandAliases));
            this.shareManager.setCommandName(shareName);
        }

    }

    // Ender chest preview sharing (/ecshare, :ec: in chat). The texts are Adventure components, so it needs Paper.
    private void setupShare() {
        try {
            Class.forName("io.papermc.paper.event.player.AsyncChatEvent");
        } catch (ClassNotFoundException e) {
            this.getLogger().info("Ender chest sharing needs Paper, it is turned off on this server.");
            return;
        }
        this.shareManager = new ShareManager(this);
        Bukkit.getPluginManager().registerEvents(new PreviewGuard(this.shareManager), this);
        Bukkit.getPluginManager().registerEvents(new ChatShareListener(this.shareManager), this);
    }

    public ShareManager getShareManager() {
        return shareManager;
    }

    private void setupHooks() {
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            this.enderChestHook = new PAPIEnderChestHook(this);
            this.enderChestHook.register();
        }

        ChestSortHook.hook();
        new InteractiveChatHook(this);
        new ShowItemHook(this);
    }

    /**
     * Applies config.yml and the lang files again without touching stored ender chests or the database.
     * The new config is parsed first and nothing is applied if it is not valid YAML, because
     * {@code reloadConfig()} would silently fall back to an empty config.
     * Needs a restart: database settings, command names and aliases, papi-identifier.
     *
     * @return null on success, otherwise why nothing was reloaded
     */
    public String reloadSettings() {
        File file = new File(this.getDataFolder(), "config.yml");
        try {
            new YamlConfiguration().load(file);
        } catch (IOException | InvalidConfigurationException e) {
            return "config.yml could not be read: " + e.getMessage();
        }

        this.reloadConfig();
        this.localeLoader.reload();
        this.enderChestManager.reloadSettings();
        if (this.shareManager != null)
            this.shareManager.reload();
        this.loadDisabledWorlds();
        return null;
    }

    private void loadDisabledWorlds() {
        this.disabledWorlds = new HashSet<>();
        this.disabledWorlds.addAll(this.getConfig().getStringList("disabled-worlds"));
        this.disabledWorlds = Collections.unmodifiableSet(this.disabledWorlds);
    }

    public Set<String> getDisabledWorlds() {
        return this.disabledWorlds;
    }

    @Override
    public void onDisable() {
        // first: once the listeners are gone an open preview would no longer be read-only
        if (this.shareManager != null)
            this.shareManager.closeAllPreviews();

        if (this.enderChestManager != null)
            this.enderChestManager.finishUp();

        if (this.packetInterceptor != null)
            packetInterceptor.shutdown();

        if (this.commandManager != null)
            this.commandManager.unregisterAll();

        if (this.dataManager != null)
            this.dataManager.finishUp();

        if (this.enderChestHook != null)
            this.enderChestHook.unregister();
    }


    public DataManager getDataManager() {
        return dataManager;
    }

    public EnderChestManager getEnderChestManager() {
        return enderChestManager;
    }

    public Messenger getMessenger() {
        return messenger;
    }

    public File getPluginFile() {
        return getFile();
    }

    public ConverterManager getConverterManager() {
        return converterManager;
    }

    public LocaleLoader getLocaleLoader() {
        return localeLoader;
    }

    public PlayerLocaleFinder getPlayerLocaleFinder() {
        return playerLocaleFinder;
    }
}
