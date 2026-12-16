package net.asuramc.asuraclass.classmanager;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

/** All persistent class data of one player. Mutated on the main thread; snapshots are copied for the DB thread. */
public final class PlayerProfile {
    public final UUID uuid;
    public String name;
    public String activeClass;          // null until the player picks a class
    public String selectedTitle;        // null = no title shown
    public long lastSwitchMillis;
    public GuiPref guiPref = GuiPref.AUTO;
    public final Map<String, ClassProgress> progress = new TreeMap<>();
    public final Set<String> titles = new LinkedHashSet<>();

    /** Not persisted. */
    public transient long sessionStartMillis;
    public transient volatile boolean dirty;

    public enum GuiPref { AUTO, PACK, PLAIN }

    public PlayerProfile(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
    }

    public ClassProgress progress(String classId) {
        return progress.get(classId);
    }

    public ClassProgress active() {
        return activeClass == null ? null : progress.get(activeClass);
    }

    public ClassProgress progressOrCreate(String classId) {
        return progress.computeIfAbsent(classId, ClassProgress::new);
    }

    public PlayerProfile copy() {
        PlayerProfile p = new PlayerProfile(uuid, name);
        p.activeClass = activeClass;
        p.selectedTitle = selectedTitle;
        p.lastSwitchMillis = lastSwitchMillis;
        p.guiPref = guiPref;
        for (ClassProgress c : progress.values()) p.progress.put(c.classId, c.copy());
        p.titles.addAll(titles);
        return p;
    }
}
