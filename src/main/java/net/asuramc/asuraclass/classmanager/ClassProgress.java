package net.asuramc.asuraclass.classmanager;

import java.util.HashMap;
import java.util.Map;

/** Per-class progression of one player. Mutated on the main thread only. */
public final class ClassProgress {
    public final String classId;
    public int level = 1;
    public long exp = 0;
    public long totalExp = 0;
    public String firstEvolution;
    public String finalEvolution;
    public long mobsKilled, elitesKilled, bossesKilled, dungeonBossesKilled;
    public long playtimeSeconds;
    public final Map<String, Integer> abilityUses = new HashMap<>();

    public ClassProgress(String classId) {
        this.classId = classId;
    }

    public ClassProgress copy() {
        ClassProgress c = new ClassProgress(classId);
        c.level = level;
        c.exp = exp;
        c.totalExp = totalExp;
        c.firstEvolution = firstEvolution;
        c.finalEvolution = finalEvolution;
        c.mobsKilled = mobsKilled;
        c.elitesKilled = elitesKilled;
        c.bossesKilled = bossesKilled;
        c.dungeonBossesKilled = dungeonBossesKilled;
        c.playtimeSeconds = playtimeSeconds;
        c.abilityUses.putAll(abilityUses);
        return c;
    }

    public long totalAbilityUses() {
        long t = 0;
        for (int v : abilityUses.values()) t += v;
        return t;
    }
}
