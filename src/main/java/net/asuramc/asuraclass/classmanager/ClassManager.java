package net.asuramc.asuraclass.classmanager;

import net.asuramc.asuraclass.AsuraClassPlugin;
import net.asuramc.asuraclass.events.ClassLevelUpEvent;
import net.asuramc.asuraclass.events.ClassSelectEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.logging.Level;

/** Central place for class selection, switching, EXP and level changes. Main thread unless noted. */
public final class ClassManager {
    public enum SwitchResult {
        OK_NEW, OK_SWITCHED, ALREADY_ACTIVE, UNKNOWN_CLASS, NO_PERMISSION, DISABLED, COOLDOWN, IN_COMBAT, WORLD_BLOCKED, BLOCKED
    }

    private final AsuraClassPlugin plugin;
    private final Map<UUID, PlayerProfile> cache = new ConcurrentHashMap<>();
    private final List<Predicate<Player>> switchBlockers = new CopyOnWriteArrayList<>();
    private volatile LevelCurve curve;
    /** Remaining cooldown seconds of the last COOLDOWN result (for messages). */
    private final Map<UUID, Long> lastCooldownLeft = new ConcurrentHashMap<>();

    public ClassManager(AsuraClassPlugin plugin) {
        this.plugin = plugin;
        refreshConfig();
    }

    public void refreshConfig() {
        var s = plugin.settings();
        this.curve = new LevelCurve(s.maxLevel, s.baseExp, s.exponent);
    }

    public LevelCurve curve() {
        return curve;
    }

    // ------------------------------------------------------------------ cache
    public PlayerProfile profile(UUID id) {
        return cache.get(id);
    }

    public PlayerProfile profile(Player p) {
        return cache.get(p.getUniqueId());
    }

    public void register(PlayerProfile p) {
        cache.put(p.uuid, p);
    }

    public PlayerProfile unregister(UUID id) {
        return cache.remove(id);
    }

    /** Removes the profile only if it is still the cached instance (a rejoin may already have replaced it). */
    public void unregister(PlayerProfile p) {
        cache.remove(p.uuid, p);
    }

    public Iterable<PlayerProfile> all() {
        return cache.values();
    }

    /** External plugins (e.g. dungeons) can veto class switching while a player is busy. */
    public void addSwitchBlocker(Predicate<Player> blocker) {
        switchBlockers.add(blocker);
    }

    // ------------------------------------------------------------------ persistence
    public void flushPlaytime(PlayerProfile p) {
        long now = System.currentTimeMillis();
        ClassProgress a = p.active();
        if (a != null && p.sessionStartMillis > 0) {
            long secs = (now - p.sessionStartMillis) / 1000L;
            if (secs > 0) {
                a.playtimeSeconds += secs;
                p.sessionStartMillis += secs * 1000L;
                p.dirty = true;
            }
        }
        if (a == null) p.sessionStartMillis = now;
    }

    public CompletableFuture<Void> save(PlayerProfile p) {
        flushPlaytime(p);
        p.dirty = false;
        return plugin.storage().save(p.copy()).whenComplete((v, t) -> {
            if (t != null) {
                p.dirty = true;
                plugin.getLogger().log(Level.SEVERE, "Failed to save class data of " + p.name, t);
            }
        });
    }

    public void saveDirty() {
        for (PlayerProfile p : cache.values()) {
            flushPlaytime(p);
            if (p.dirty) save(p);
        }
    }

    // ------------------------------------------------------------------ select / switch
    public SwitchResult selectClass(Player player, String classId) {
        PlayerProfile profile = profile(player);
        ClassDefinition def = plugin.registry().get(classId);
        if (profile == null || def == null) return SwitchResult.UNKNOWN_CLASS;
        if (classId.equals(profile.activeClass)) return SwitchResult.ALREADY_ACTIVE;
        var s = plugin.settings();
        if (s.requireClassPermission && !player.hasPermission("asuraclass.class." + classId)) return SwitchResult.NO_PERMISSION;

        boolean first = profile.activeClass == null;
        if (!first && !player.hasPermission("asuraclass.bypass.switch")) {
            if (!s.switchEnabled) return SwitchResult.DISABLED;
            long left = s.switchCooldownSeconds - (System.currentTimeMillis() - profile.lastSwitchMillis) / 1000L;
            if (left > 0) {
                lastCooldownLeft.put(player.getUniqueId(), left);
                return SwitchResult.COOLDOWN;
            }
            if (s.switchBlockInCombat && plugin.combat().inCombat(player.getUniqueId(), s.combatSeconds)) return SwitchResult.IN_COMBAT;
            if (s.switchBlockedWorlds.contains(player.getWorld().getName().toLowerCase(Locale.ROOT))) return SwitchResult.WORLD_BLOCKED;
            for (Predicate<Player> b : switchBlockers) {
                try {
                    if (b.test(player)) return SwitchResult.BLOCKED;
                } catch (RuntimeException e) {
                    plugin.getLogger().log(Level.WARNING, "Switch blocker threw", e);
                }
            }
        }
        String old = profile.activeClass;
        activate(profile, classId);
        Bukkit.getPluginManager().callEvent(new ClassSelectEvent(player, old, classId));
        save(profile);
        return first ? SwitchResult.OK_NEW : SwitchResult.OK_SWITCHED;
    }

    public long cooldownLeft(UUID id) {
        return lastCooldownLeft.getOrDefault(id, 0L);
    }

    /** Sets the active class without any restriction check (also used by admin commands). */
    public void activate(PlayerProfile profile, String classId) {
        flushPlaytime(profile);
        profile.progressOrCreate(classId);
        profile.activeClass = classId;
        profile.lastSwitchMillis = System.currentTimeMillis();
        profile.sessionStartMillis = System.currentTimeMillis();
        profile.dirty = true;
    }

    // ------------------------------------------------------------------ exp / levels
    /** Pure math: adds EXP, levels up as needed, returns number of levels gained. No Bukkit calls. */
    public int applyExp(ClassProgress c, long amount) {
        if (amount <= 0) return 0;
        c.totalExp += amount;
        int gained = 0;
        int max = curve.maxLevel();
        if (c.level >= max) {
            c.exp = 0;
            return 0;
        }
        c.exp += amount;
        while (c.level < max) {
            long need = curve.expToNext(c.level);
            if (c.exp < need) break;
            c.exp -= need;
            c.level++;
            gained++;
        }
        if (c.level >= max) c.exp = 0;
        return gained;
    }

    /** Gives EXP to the player's active class and plays feedback. Returns EXP actually applied. */
    public long addExp(Player player, long amount, ExpSource source) {
        PlayerProfile profile = profile(player);
        if (profile == null || profile.activeClass == null || amount <= 0) return 0;
        return addExp(player, profile, profile.activeClass, amount, source);
    }

    public long addExp(Player player, PlayerProfile profile, String classId, long amount, ExpSource source) {
        ClassProgress c = profile.progress(classId);
        ClassDefinition def = plugin.registry().get(classId);
        if (c == null || def == null || amount <= 0) return 0;
        int old = c.level;
        applyExp(c, amount);
        profile.dirty = true;
        if (c.level > old) onLevelUp(player, def, old, c.level);
        return amount;
    }

    private void onLevelUp(Player player, ClassDefinition def, int oldLevel, int newLevel) {
        var s = plugin.settings();
        Bukkit.getPluginManager().callEvent(new ClassLevelUpEvent(player, def.id(), oldLevel, newLevel));
        TagResolver r = TagResolver.resolver(
                Placeholder.unparsed("class", def.name()),
                Placeholder.styling("class_color", def.color()),
                Placeholder.unparsed("level", Integer.toString(newLevel)));
        player.sendMessage(plugin.messages().get("exp.level-up", r));
        boolean milestone = false;
        for (int l = oldLevel + 1; l <= newLevel; l++) {
            if (s.milestoneLevels.contains(l)) {
                milestone = true;
                String key = "evolution.milestone-" + l;
                String raw = plugin.messages().raw(key);
                if (!raw.startsWith("<red>Missing")) player.sendMessage(plugin.messages().get(key));
                Component t = Component.text("AWAKENING").color(def.color());
                player.showTitle(Title.title(t, plugin.messages().plain(key),
                        Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(3), Duration.ofMillis(800))));
            }
        }
        plugin.fx().levelUp(player, s, milestone);
    }

    // ------------------------------------------------------------------ admin helpers (pure data, any thread safe for offline copies)
    public void setLevel(PlayerProfile p, String classId, int level) {
        ClassProgress c = p.progressOrCreate(classId);
        c.level = Math.max(1, Math.min(curve.maxLevel(), level));
        c.exp = 0;
        p.dirty = true;
    }

    public void resetAll(PlayerProfile p) {
        p.progress.clear();
        p.titles.clear();
        p.activeClass = null;
        p.selectedTitle = null;
        p.lastSwitchMillis = 0;
        p.dirty = true;
    }

    /**
     * Edits a player's profile by name, whether online or offline. For online players the edit runs on the main thread
     * on the live profile; for offline players it is applied to a freshly loaded copy and saved.
     * The edit must be pure data (no Bukkit calls). {@code done} is called on the main thread: true if applied.
     */
    public void editByName(String name, Consumer<PlayerProfile> edit, Consumer<Boolean> done) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            PlayerProfile p = profile(online);
            if (p == null) {
                done.accept(false);
                return;
            }
            edit.accept(p);
            save(p);
            done.accept(true);
            return;
        }
        OfflinePlayer off = Bukkit.getOfflinePlayerIfCached(name);
        if (off == null) {
            done.accept(false);
            return;
        }
        plugin.storage().load(off.getUniqueId(), name == null ? "?" : name).thenCompose(p -> {
            edit.accept(p);
            return plugin.storage().save(p);
        }).whenComplete((v, t) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (t != null) plugin.getLogger().log(Level.SEVERE, "Offline edit of " + name + " failed", t);
            done.accept(t == null);
        }));
    }
}
