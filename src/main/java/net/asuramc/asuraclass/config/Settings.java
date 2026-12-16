package net.asuramc.asuraclass.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Immutable snapshot of config.yml. A new instance is created on every (re)load. */
public final class Settings {
    // storage
    public final String dbFile;
    public final int autosaveMinutes;
    public final boolean kickOnLoadFailure;
    // leveling
    public final int maxLevel;
    public final double baseExp;
    public final double exponent;
    public final int firstEvolutionLevel;
    public final int finalEvolutionLevel;
    public final Set<Integer> milestoneLevels;
    // exp
    public final Set<String> expDisabledWorlds;
    public final boolean showGainActionbar;
    public final double hostileDefault;
    public final Map<String, Double> mobExp;
    public final double eliteExp, bossExp, dungeonBossExp, worldBossExp;
    public final Set<String> eliteTags, bossTags, dungeonBossTags, worldBossTags, bossEntityTypes;
    public final double eliteMinMaxHealth;
    // anti farm
    public final boolean dimEnabled;
    public final long dimWindowMs;
    public final int dimFreeKills, dimEliteFreeKills;
    public final double dimDecay, dimMin;
    public final boolean dimExemptBosses;
    public final boolean afkEnabled;
    public final long afkMs;
    public final double afkMinMove;
    public final boolean afkElites;
    public final boolean clusterEnabled;
    public final long clusterWindowMs;
    public final double clusterRadius;
    public final int clusterMaxKills;
    public final double clusterMultiplier;
    public final Map<String, Double> spawnReasonMultipliers;
    // classes / switching
    public final boolean requireClassPermission;
    public final boolean switchEnabled;
    public final int switchCooldownSeconds;
    public final boolean switchBlockInCombat;
    public final int combatSeconds;
    public final Set<String> switchBlockedWorlds;
    public final Set<String> abilityDisabledWorlds;
    // effects
    public final String levelUpSound, levelUpParticle, milestoneSound, milestoneParticle;
    public final boolean particlesEnabled;

    public Settings(FileConfiguration c) {
        dbFile = c.getString("storage.file", "playerdata.db");
        autosaveMinutes = Math.max(1, c.getInt("storage.autosave-minutes", 5));
        kickOnLoadFailure = c.getBoolean("storage.kick-on-load-failure", true);

        maxLevel = Math.max(2, c.getInt("leveling.max-level", 100));
        baseExp = Math.max(1, c.getDouble("leveling.base-exp", 20));
        exponent = Math.max(0.1, c.getDouble("leveling.exponent", 1.4));
        firstEvolutionLevel = c.getInt("leveling.first-evolution-level", 50);
        finalEvolutionLevel = c.getInt("leveling.final-evolution-level", 100);
        milestoneLevels = new HashSet<>(c.getIntegerList("leveling.milestone-levels"));

        expDisabledWorlds = lower(c.getStringList("exp.disabled-worlds"));
        showGainActionbar = c.getBoolean("exp.show-gain-actionbar", true);
        hostileDefault = c.getDouble("exp.hostile-default", 12);
        mobExp = new HashMap<>();
        ConfigurationSection mobs = c.getConfigurationSection("exp.mobs");
        if (mobs != null) for (String k : mobs.getKeys(false)) mobExp.put(k.toUpperCase(Locale.ROOT), mobs.getDouble(k));
        eliteExp = c.getDouble("exp.elite", 60);
        bossExp = c.getDouble("exp.boss", 600);
        dungeonBossExp = c.getDouble("exp.dungeon-boss", 900);
        worldBossExp = c.getDouble("exp.world-boss", 1500);
        eliteTags = lower(c.getStringList("exp.elite-tags"));
        bossTags = lower(c.getStringList("exp.boss-tags"));
        dungeonBossTags = lower(c.getStringList("exp.dungeon-boss-tags"));
        worldBossTags = lower(c.getStringList("exp.world-boss-tags"));
        bossEntityTypes = upper(c.getStringList("exp.boss-entity-types"));
        eliteMinMaxHealth = c.getDouble("exp.elite-min-max-health", 60.0);

        String af = "exp.anti-farm.";
        dimEnabled = c.getBoolean(af + "diminishing.enabled", true);
        dimWindowMs = c.getLong(af + "diminishing.window-seconds", 300) * 1000L;
        dimFreeKills = c.getInt(af + "diminishing.free-kills", 25);
        dimEliteFreeKills = c.getInt(af + "diminishing.elite-free-kills", 10);
        dimDecay = c.getDouble(af + "diminishing.decay-per-kill", 0.04);
        dimMin = c.getDouble(af + "diminishing.min-multiplier", 0.10);
        dimExemptBosses = c.getBoolean(af + "diminishing.exempt-bosses", true);
        afkEnabled = c.getBoolean(af + "afk.enabled", true);
        afkMs = c.getLong(af + "afk.seconds", 120) * 1000L;
        afkMinMove = c.getDouble(af + "afk.min-move-distance", 2.0);
        afkElites = c.getBoolean(af + "afk.applies-to-elites", false);
        clusterEnabled = c.getBoolean(af + "cluster.enabled", true);
        clusterWindowMs = c.getLong(af + "cluster.window-seconds", 60) * 1000L;
        clusterRadius = c.getDouble(af + "cluster.radius", 8.0);
        clusterMaxKills = c.getInt(af + "cluster.max-kills", 15);
        clusterMultiplier = c.getDouble(af + "cluster.multiplier", 0.25);
        spawnReasonMultipliers = new HashMap<>();
        ConfigurationSection sr = c.getConfigurationSection(af + "spawn-reasons");
        if (sr != null) for (String k : sr.getKeys(false)) spawnReasonMultipliers.put(k.toUpperCase(Locale.ROOT), sr.getDouble(k));

        requireClassPermission = c.getBoolean("classes.require-permission", false);
        switchEnabled = c.getBoolean("switching.enabled", true);
        switchCooldownSeconds = c.getInt("switching.cooldown-seconds", 300);
        switchBlockInCombat = c.getBoolean("switching.block-in-combat", true);
        combatSeconds = c.getInt("switching.combat-seconds", 15);
        switchBlockedWorlds = lower(c.getStringList("switching.blocked-worlds"));
        abilityDisabledWorlds = lower(c.getStringList("worlds.disabled-worlds"));

        levelUpSound = c.getString("effects.level-up-sound", "entity.player.levelup");
        levelUpParticle = c.getString("effects.level-up-particle", "end_rod");
        milestoneSound = c.getString("effects.milestone-sound", "ui.toast.challenge_complete");
        milestoneParticle = c.getString("effects.milestone-particle", "totem_of_undying");
        particlesEnabled = c.getBoolean("effects.particles-enabled", true);
    }

    private static Set<String> lower(List<String> l) {
        Set<String> s = new HashSet<>();
        for (String x : l) s.add(x.toLowerCase(Locale.ROOT));
        return s;
    }

    private static Set<String> upper(List<String> l) {
        Set<String> s = new HashSet<>();
        for (String x : l) s.add(x.toUpperCase(Locale.ROOT));
        return s;
    }
}
