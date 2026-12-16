package net.asuramc.asuraclass;

import net.asuramc.asuraclass.classmanager.ClassManager;
import net.asuramc.asuraclass.classmanager.ClassRegistry;
import net.asuramc.asuraclass.classmanager.CombatTracker;
import net.asuramc.asuraclass.classmanager.ExpService;
import net.asuramc.asuraclass.classmanager.PlayerProfile;
import net.asuramc.asuraclass.commands.ClassAdminCommand;
import net.asuramc.asuraclass.commands.ClassCommand;
import net.asuramc.asuraclass.config.Messages;
import net.asuramc.asuraclass.config.Settings;
import net.asuramc.asuraclass.effects.Fx;
import net.asuramc.asuraclass.evolution.EvolutionService;
import net.asuramc.asuraclass.gui.GuiManager;
import net.asuramc.asuraclass.listeners.CombatListener;
import net.asuramc.asuraclass.listeners.ConnectionListener;
import net.asuramc.asuraclass.listeners.ExpListener;
import net.asuramc.asuraclass.listeners.GuiListener;
import net.asuramc.asuraclass.listeners.PackListener;
import net.asuramc.asuraclass.resourcepack.ResourcePackManager;
import net.asuramc.asuraclass.storage.SqliteStorage;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;

/** AsuraMC class system - phase 1: foundation, class tree, levels/EXP, evolution choices, menus, resource-pack GUI. */
public final class AsuraClassPlugin extends JavaPlugin {
    private volatile Settings settings;
    private volatile Messages messages;
    private volatile ClassRegistry registry;
    private SqliteStorage storage;
    private ClassManager classManager;
    private ExpService exp;
    private EvolutionService evolution;
    private CombatTracker combat;
    private Fx fx;
    private GuiManager gui;
    private ResourcePackManager packs;
    private ConnectionListener connections;
    private BukkitTask autosave;
    private boolean started;

    // ------------------------------------------------------------------ accessors
    public Settings settings() { return settings; }
    public Messages messages() { return messages; }
    public ClassRegistry registry() { return registry; }
    public SqliteStorage storage() { return storage; }
    public ClassManager classManager() { return classManager; }
    public ExpService exp() { return exp; }
    public EvolutionService evolution() { return evolution; }
    public CombatTracker combat() { return combat; }
    public Fx fx() { return fx; }
    public GuiManager gui() { return gui; }
    public ResourcePackManager packs() { return packs; }

    // ------------------------------------------------------------------ lifecycle
    @Override
    public void onEnable() {
        try {
            for (String f : new String[]{"config.yml", "messages.yml", "classes.yml", "gui.yml", "resourcepack.yml"}) {
                if (!new File(getDataFolder(), f).exists()) saveResource(f, false);
            }
            this.settings = new Settings(load("config.yml"));
            this.messages = new Messages(load("messages.yml"));
            this.registry = ClassRegistry.load(load("classes.yml"), getLogger());
            FileConfiguration guiCfg = load("gui.yml");
            FileConfiguration rpCfg = load("resourcepack.yml");

            this.storage = new SqliteStorage(new File(getDataFolder(), settings.dbFile), getLogger(), settings.maxLevel);
            storage.init();

            this.fx = new Fx(getLogger());
            this.combat = new CombatTracker();
            this.classManager = new ClassManager(this);
            this.exp = new ExpService(this);
            this.evolution = new EvolutionService(this);
            this.packs = new ResourcePackManager(this);
            this.packs.reload(guiCfg, rpCfg);
            this.gui = new GuiManager(this, guiCfg);
        } catch (Exception e) {
            getLogger().log(Level.SEVERE, "AsuraClass failed to start - check your configuration files.", e);
            if (storage != null) storage.close();
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        this.connections = new ConnectionListener(this);
        var pm = Bukkit.getPluginManager();
        pm.registerEvents(connections, this);
        pm.registerEvents(new ExpListener(this), this);
        pm.registerEvents(new CombatListener(this), this);
        pm.registerEvents(new GuiListener(), this);
        pm.registerEvents(new PackListener(this), this);

        var cc = getCommand("class");
        if (cc != null) {
            ClassCommand h = new ClassCommand(this);
            cc.setExecutor(h);
            cc.setTabCompleter(h);
        }
        var ac = getCommand("classadmin");
        if (ac != null) {
            ClassAdminCommand h = new ClassAdminCommand(this);
            ac.setExecutor(h);
            ac.setTabCompleter(h);
        }

        long period = 20L * 60 * settings.autosaveMinutes;
        autosave = Bukkit.getScheduler().runTaskTimer(this, () -> classManager.saveDirty(), period, period);

        for (Player p : Bukkit.getOnlinePlayers()) loadProfileLater(p);   // plugin enabled while players are online
        reportIntegrations();
        started = true;
        getLogger().info("AsuraClass enabled: " + registry.classes().size() + " classes, " + registry.evolutions().size() + " evolutions.");
    }

    @Override
    public void onDisable() {
        if (autosave != null) autosave.cancel();
        if (started && classManager != null) {
            for (PlayerProfile p : classManager.all()) classManager.save(p);
        }
        if (storage != null) storage.close();   // waits for every queued save
    }

    // ------------------------------------------------------------------ config
    private FileConfiguration load(String name) {
        File f = new File(getDataFolder(), name);
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(f);
        try (InputStream in = getResource(name)) {
            if (in != null) cfg.setDefaults(YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8)));
        } catch (Exception e) {
            getLogger().log(Level.WARNING, "Could not read bundled defaults for " + name, e);
        }
        return cfg;
    }

    /** Re-reads every config file. Everything is parsed first, so a broken file leaves the old settings active. */
    public void reloadAll() {
        Settings ns = new Settings(load("config.yml"));
        Messages nm = new Messages(load("messages.yml"));
        ClassRegistry nr = ClassRegistry.load(load("classes.yml"), getLogger());
        FileConfiguration guiCfg = load("gui.yml");
        FileConfiguration rpCfg = load("resourcepack.yml");
        gui.reload(guiCfg);            // throws before any swap if gui.yml is invalid
        this.settings = ns;
        this.messages = nm;
        this.registry = nr;
        classManager.refreshConfig();
        packs.reload(guiCfg, rpCfg);
    }

    // ------------------------------------------------------------------ helpers
    /** Loads a profile asynchronously for a player who is already online (late enable, or a quick re-login). */
    public void loadProfileLater(Player p) {
        storage.load(p.getUniqueId(), p.getName()).whenComplete((profile, t) -> Bukkit.getScheduler().runTask(this, () -> {
            if (!p.isOnline()) return;
            if (t != null) {
                getLogger().log(Level.SEVERE, "Could not load class data for " + p.getName(), t);
                if (settings.kickOnLoadFailure) p.kick(messages.plain("general.load-failed"));
                return;
            }
            if (classManager.profile(p) == null) classManager.register(profile);
            connections.ready(p, classManager.profile(p));
        }));
    }

    private void reportIntegrations() {
        for (String dep : new String[]{"LuckPerms", "PlaceholderAPI", "TAB", "Vault", "ViaVersion"}) {
            boolean on = Bukkit.getPluginManager().isPluginEnabled(dep);
            getLogger().info("Optional integration " + dep + ": " + (on ? "detected" : "not installed")
                    + (dep.equals("ViaVersion") ? (on ? " (legacy client detection active)" : " (legacy clients such as Eaglercraft cannot be auto-detected; use /class gui plain)")
                    : on ? " (support arrives in a later update)" : ""));
        }
    }
}
