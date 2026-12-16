package net.asuramc.asuraclass.classmanager;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Remembers when a player last fought, for class-switch restrictions. */
public final class CombatTracker {
    private final Map<UUID, Long> last = new ConcurrentHashMap<>();

    public void tag(UUID id) {
        last.put(id, System.currentTimeMillis());
    }

    public boolean inCombat(UUID id, int seconds) {
        Long t = last.get(id);
        return t != null && System.currentTimeMillis() - t < seconds * 1000L;
    }

    public void clear(UUID id) {
        last.remove(id);
    }
}
