package net.asuramc.asuraclass.classmanager;

import net.asuramc.asuraclass.AsuraClassPlugin;
import net.asuramc.asuraclass.config.Settings;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Kill -> class EXP, including the anti-farming rules. Main thread only. */
public final class ExpService {
    public enum Category { NORMAL, ELITE, BOSS, DUNGEON_BOSS, WORLD_BOSS }

    private record KillPoint(long time, UUID world, double x, double y, double z) {}

    private static final class Window {
        long start;
        int count;
    }

    private static final class FarmState {
        long lastActive = System.currentTimeMillis();
        UUID anchorWorld;
        double ax, ay, az;
        final Map<String, Window> windows = new HashMap<>();
        final ArrayDeque<KillPoint> recent = new ArrayDeque<>();
    }

    private final AsuraClassPlugin plugin;
    private final NamespacedKey spawnKey;
    private final Map<UUID, FarmState> states = new ConcurrentHashMap<>();

    public ExpService(AsuraClassPlugin plugin) {
        this.plugin = plugin;
        this.spawnKey = new NamespacedKey(plugin, "spawn_multiplier");
    }

    public void forget(UUID id) {
        states.remove(id);
    }

    // ------------------------------------------------------------------ activity (AFK detection)
    public void touch(Player p, Location at) {
        FarmState st = states.computeIfAbsent(p.getUniqueId(), k -> new FarmState());
        UUID w = at.getWorld() == null ? null : at.getWorld().getUID();
        double min = plugin.settings().afkMinMove;
        if (st.anchorWorld == null || !st.anchorWorld.equals(w)) {
            set(st, w, at);
            return;
        }
        double dx = at.getX() - st.ax, dy = at.getY() - st.ay, dz = at.getZ() - st.az;
        if (dx * dx + dy * dy + dz * dz >= min * min) set(st, w, at);
    }

    private static void set(FarmState st, UUID w, Location at) {
        st.anchorWorld = w;
        st.ax = at.getX();
        st.ay = at.getY();
        st.az = at.getZ();
        st.lastActive = System.currentTimeMillis();
    }

    // ------------------------------------------------------------------ spawn tagging
    public void onSpawn(LivingEntity e, CreatureSpawnEvent.SpawnReason reason) {
        Double m = plugin.settings().spawnReasonMultipliers.get(reason.name());
        if (m != null && m != 1.0) e.getPersistentDataContainer().set(spawnKey, PersistentDataType.DOUBLE, m);
    }

    // ------------------------------------------------------------------ classification
    public Category classify(LivingEntity e) {
        Settings s = plugin.settings();
        Set<String> tags = e.getScoreboardTags();
        if (!tags.isEmpty()) {
            for (String t : tags) {
                String l = t.toLowerCase(Locale.ROOT);
                if (s.worldBossTags.contains(l)) return Category.WORLD_BOSS;
            }
            for (String t : tags) {
                String l = t.toLowerCase(Locale.ROOT);
                if (s.dungeonBossTags.contains(l)) return Category.DUNGEON_BOSS;
            }
            for (String t : tags) {
                String l = t.toLowerCase(Locale.ROOT);
                if (s.bossTags.contains(l)) return Category.BOSS;
            }
        }
        if (s.bossEntityTypes.contains(e.getType().name())) return Category.BOSS;
        for (String t : tags) {
            if (s.eliteTags.contains(t.toLowerCase(Locale.ROOT))) return Category.ELITE;
        }
        if (s.eliteMinMaxHealth > 0) {
            AttributeInstance hp = e.getAttribute(Attribute.MAX_HEALTH);
            if (hp != null && hp.getValue() >= s.eliteMinMaxHealth) return Category.ELITE;
        }
        return Category.NORMAL;
    }

    // ------------------------------------------------------------------ the kill
    public void handleKill(Player killer, LivingEntity victim) {
        PlayerProfile profile = plugin.classManager().profile(killer);
        if (profile == null || profile.activeClass == null) return;
        ClassProgress prog = profile.active();
        if (prog == null) return;
        Settings s = plugin.settings();
        Category cat = classify(victim);
        if (cat == Category.NORMAL && !(victim instanceof Enemy)) return;

        // statistics are always counted
        prog.mobsKilled++;
        if (cat == Category.ELITE) prog.elitesKilled++;
        if (cat == Category.BOSS || cat == Category.DUNGEON_BOSS || cat == Category.WORLD_BOSS) prog.bossesKilled++;
        if (cat == Category.DUNGEON_BOSS) prog.dungeonBossesKilled++;
        profile.dirty = true;

        if (s.expDisabledWorlds.contains(killer.getWorld().getName().toLowerCase(Locale.ROOT))) return;

        double base = switch (cat) {
            case NORMAL -> s.mobExp.getOrDefault(victim.getType().name(), s.hostileDefault);
            case ELITE -> s.eliteExp;
            case BOSS -> s.bossExp;
            case DUNGEON_BOSS -> s.dungeonBossExp;
            case WORLD_BOSS -> s.worldBossExp;
        };
        if (base <= 0) return;

        long now = System.currentTimeMillis();
        touch(killer, killer.getLocation());
        FarmState st = states.computeIfAbsent(killer.getUniqueId(), k -> new FarmState());
        boolean boss = cat == Category.BOSS || cat == Category.DUNGEON_BOSS || cat == Category.WORLD_BOSS;

        double mult = 1.0;
        String reason = null;

        // 1) spawner / egg mobs
        if (!boss) {
            Double sm = victim.getPersistentDataContainer().get(spawnKey, PersistentDataType.DOUBLE);
            if (sm != null && sm < mult) {
                mult = Math.max(0, sm);
                reason = "exp.reason-spawner";
            }
        }
        // 2) AFK
        if (s.afkEnabled && !boss && (cat == Category.NORMAL || s.afkElites) && now - st.lastActive > s.afkMs) {
            mult = 0;
            reason = "exp.reason-afk";
        }
        // 3) diminishing returns per mob type
        if (s.dimEnabled && !(boss && s.dimExemptBosses)) {
            String key = cat.name() + ":" + victim.getType().name();
            if (st.windows.size() > 64) st.windows.values().removeIf(w -> now - w.start > s.dimWindowMs);
            Window w = st.windows.computeIfAbsent(key, k -> new Window());
            if (now - w.start > s.dimWindowMs) {
                w.start = now;
                w.count = 0;
            }
            w.count++;
            int free = cat == Category.NORMAL ? s.dimFreeKills : s.dimEliteFreeKills;
            int over = w.count - free;
            if (over > 0) {
                double m = Math.max(s.dimMin, 1.0 - s.dimDecay * over);
                if (m < mult) {
                    mult = m;
                    reason = "exp.reason-farm";
                }
            }
        }
        // 4) kill clusters (grinders)
        if (s.clusterEnabled && cat == Category.NORMAL) {
            Location l = victim.getLocation();
            UUID wid = l.getWorld() == null ? null : l.getWorld().getUID();
            while (!st.recent.isEmpty() && now - st.recent.peekFirst().time() > s.clusterWindowMs) st.recent.pollFirst();
            int near = 0;
            double r2 = s.clusterRadius * s.clusterRadius;
            for (KillPoint k : st.recent) {
                if (k.world().equals(wid)) {
                    double dx = k.x() - l.getX(), dy = k.y() - l.getY(), dz = k.z() - l.getZ();
                    if (dx * dx + dy * dy + dz * dz <= r2) near++;
                }
            }
            if (wid != null) {
                st.recent.addLast(new KillPoint(now, wid, l.getX(), l.getY(), l.getZ()));
                while (st.recent.size() > 200) st.recent.pollFirst();
            }
            if (near >= s.clusterMaxKills && s.clusterMultiplier < mult) {
                mult = s.clusterMultiplier;
                reason = "exp.reason-cluster";
            }
        }

        long amount = Math.round(base * mult);
        if (mult > 0 && amount < 1) amount = 1;
        if (amount <= 0) {
            if (reason != null && s.showGainActionbar) {
                killer.sendActionBar(plugin.messages().plain("exp.gain-reduced",
                        Placeholder.unparsed("amount", "0"), Placeholder.parsed("reason", plugin.messages().raw(reason))));
            }
            return;
        }
        plugin.classManager().addExp(killer, profile, profile.activeClass, amount, ExpSource.KILL);
        if (s.showGainActionbar) {
            ClassDefinition def = plugin.registry().get(profile.activeClass);
            if (reason != null) {
                killer.sendActionBar(plugin.messages().plain("exp.gain-reduced",
                        Placeholder.unparsed("amount", Long.toString(amount)),
                        Placeholder.parsed("reason", plugin.messages().raw(reason))));
            } else if (def != null) {
                TagResolver r = TagResolver.resolver(Placeholder.unparsed("amount", Long.toString(amount)),
                        Placeholder.unparsed("class", def.name()), Placeholder.styling("class_color", def.color()));
                killer.sendActionBar(plugin.messages().plain("exp.gain", r));
            }
        }
    }
}
