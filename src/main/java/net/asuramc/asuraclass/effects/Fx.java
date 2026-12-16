package net.asuramc.asuraclass.effects;

import net.asuramc.asuraclass.config.Settings;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/** Small, safe helpers for sounds and particles. Names come from config, so nothing is hard-wired to enum constants. */
public final class Fx {
    private final Logger log;
    private final Map<String, Optional<Particle>> particleCache = new ConcurrentHashMap<>();

    public Fx(Logger log) {
        this.log = log;
    }

    public void sound(Player p, String key, float volume, float pitch) {
        if (key == null || key.isBlank()) return;
        p.playSound(p.getLocation(), key, volume, pitch);
    }

    /** Spawns a particle that needs no extra data. Unknown names are logged once and ignored. */
    public void particle(Location at, String name, int count, double dx, double dy, double dz, double speed) {
        if (name == null || name.isBlank() || at.getWorld() == null) return;
        Optional<Particle> p = particleCache.computeIfAbsent(name.toLowerCase(), n -> {
            NamespacedKey k = NamespacedKey.fromString(n.contains(":") ? n : "minecraft:" + n);
            Particle found = k == null ? null : Registry.PARTICLE_TYPE.get(k);
            if (found == null) log.warning("Unknown particle in config: " + n);
            return Optional.ofNullable(found);
        });
        if (p.isEmpty()) return;
        try {
            at.getWorld().spawnParticle(p.get(), at, Math.min(count, 60), dx, dy, dz, speed);
        } catch (IllegalArgumentException ex) {
            particleCache.put(name.toLowerCase(), Optional.empty());
            log.warning("Particle '" + name + "' needs extra data and cannot be used here.");
        }
    }

    public void levelUp(Player p, Settings s, boolean milestone) {
        sound(p, milestone ? s.milestoneSound : s.levelUpSound, 1f, 1f);
        if (s.particlesEnabled) {
            Location l = p.getLocation().add(0, 1, 0);
            particle(l, milestone ? s.milestoneParticle : s.levelUpParticle, milestone ? 40 : 18, 0.5, 0.8, 0.5, 0.05);
        }
    }
}
