package net.asuramc.asuraclass.classmanager;

import net.kyori.adventure.text.format.TextColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/** Immutable, validated view of classes.yml. */
public final class ClassRegistry {
    private final Map<String, ClassDefinition> classes;
    private final Map<String, EvolutionDefinition> evolutions;

    private ClassRegistry(Map<String, ClassDefinition> classes, Map<String, EvolutionDefinition> evolutions) {
        this.classes = classes;
        this.evolutions = evolutions;
    }

    public Collection<ClassDefinition> classes() {
        return classes.values();
    }

    public ClassDefinition get(String id) {
        return id == null ? null : classes.get(id);
    }

    public EvolutionDefinition evolution(String id) {
        return id == null ? null : evolutions.get(id);
    }

    public Collection<EvolutionDefinition> evolutions() {
        return evolutions.values();
    }

    /**
     * @throws IllegalArgumentException if the file is structurally unusable
     */
    public static ClassRegistry load(FileConfiguration cfg, Logger log) {
        ConfigurationSection root = cfg.getConfigurationSection("classes");
        if (root == null) throw new IllegalArgumentException("classes.yml has no 'classes' section");
        Map<String, ClassDefinition> classes = new LinkedHashMap<>();
        Map<String, EvolutionDefinition> evos = new LinkedHashMap<>();

        for (String id : root.getKeys(false)) {
            ConfigurationSection c = root.getConfigurationSection(id);
            if (c == null) continue;
            if (!id.equals(id.toLowerCase())) throw new IllegalArgumentException("class id must be lower case: " + id);
            TextColor color = color(c.getString("color"), TextColor.color(0xFFFFFF));
            TextColor accent = color(c.getString("accent-color"), color);

            List<SkillInfo> passives = new ArrayList<>();
            for (Map<?, ?> m : c.getMapList("passives")) {
                passives.add(new SkillInfo(str(m.get("name")), num(m.get("unlock-level"), 1), str(m.get("description"))));
            }
            List<SkillInfo> skills = new ArrayList<>();
            for (Map<?, ?> m : c.getMapList("base-skills")) {
                skills.add(new SkillInfo(str(m.get("name")), num(m.get("level"), 1), ""));
            }
            SkillInfo ult = new SkillInfo(c.getString("base-ultimate.name", "Ultimate"), c.getInt("base-ultimate.level", 30), "");

            List<EvolutionDefinition> firsts = new ArrayList<>();
            List<EvolutionDefinition> finals = new ArrayList<>();
            ConfigurationSection es = c.getConfigurationSection("evolutions");
            if (es != null) {
                for (String eid : es.getKeys(false)) {
                    ConfigurationSection e = es.getConfigurationSection(eid);
                    if (e == null) continue;
                    List<SkillInfo> eskills = new ArrayList<>();
                    for (Map<?, ?> m : e.getMapList("skills")) {
                        eskills.add(new SkillInfo(str(m.get("name")), num(m.get("level"), 60), ""));
                    }
                    EvolutionDefinition first = new EvolutionDefinition(eid, e.getString("name", eid), 1, id, null,
                            e.getString("description", ""), e.getString("ultimate", ""), eskills);
                    register(evos, first);
                    firsts.add(first);
                    ConfigurationSection fs = e.getConfigurationSection("finals");
                    if (fs != null) {
                        for (String fid : fs.getKeys(false)) {
                            ConfigurationSection f = fs.getConfigurationSection(fid);
                            if (f == null) continue;
                            EvolutionDefinition fin = new EvolutionDefinition(fid, f.getString("name", fid), 2, id, eid,
                                    f.getString("description", ""), f.getString("ultimate", ""), List.of());
                            register(evos, fin);
                            finals.add(fin);
                        }
                    }
                    if (fs == null || fs.getKeys(false).size() != 2) {
                        log.warning("Evolution '" + eid + "' should have exactly 2 final evolutions.");
                    }
                }
            }
            if (firsts.size() != 2) log.warning("Class '" + id + "' should have exactly 2 first evolutions (has " + firsts.size() + ").");

            classes.put(id, new ClassDefinition(id, c.getString("name", id), c.getString("role", ""),
                    c.getString("description", ""), color, accent,
                    c.getString("mechanic.name", ""), c.getString("mechanic.description", ""),
                    List.copyOf(passives), List.copyOf(skills), ult, List.copyOf(firsts), List.copyOf(finals)));
        }
        if (classes.isEmpty()) throw new IllegalArgumentException("classes.yml defines no classes");
        return new ClassRegistry(Collections.unmodifiableMap(classes), Collections.unmodifiableMap(evos));
    }

    private static void register(Map<String, EvolutionDefinition> map, EvolutionDefinition e) {
        if (map.put(e.id(), e) != null) throw new IllegalArgumentException("duplicate evolution id: " + e.id());
    }

    private static TextColor color(String hex, TextColor def) {
        if (hex == null) return def;
        TextColor c = TextColor.fromHexString(hex);
        return c == null ? def : c;
    }

    private static String str(Object o) {
        return o == null ? "" : o.toString();
    }

    private static int num(Object o, int def) {
        return o instanceof Number n ? n.intValue() : def;
    }
}
