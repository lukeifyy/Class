package net.asuramc.asuraclass.gui.menus;

import net.asuramc.asuraclass.AsuraClassPlugin;
import net.asuramc.asuraclass.classmanager.ClassDefinition;
import net.asuramc.asuraclass.classmanager.ClassProgress;
import net.asuramc.asuraclass.classmanager.EvolutionDefinition;
import net.asuramc.asuraclass.classmanager.PlayerProfile;
import net.asuramc.asuraclass.classmanager.SkillInfo;
import net.asuramc.asuraclass.gui.Lore;
import org.bukkit.entity.Player;

/** Class profile: level, EXP, abilities, mechanic, statistics, title. */
public final class ProfileMenu extends ClassMenu {
    public ProfileMenu(AsuraClassPlugin plugin, Player player) {
        super(plugin, player);
    }

    @Override
    protected String menuKey() {
        return "profile";
    }

    @Override
    protected String classKey() {
        PlayerProfile p = profile();
        return p == null ? null : p.activeClass;
    }

    @Override
    protected String plainTitle() {
        return "Class Profile";
    }

    private static String line(SkillInfo s, int level, String col) {
        boolean open = level >= s.unlockLevel();
        return open ? "<green>\u2714 " + col + s.name() : "<dark_gray>\u2716 " + s.name() + " <dark_gray>(Lv " + s.unlockLevel() + ")";
    }

    @Override
    protected void render() {
        PlayerProfile pr = profile();
        ClassDefinition def = activeDef();
        ClassProgress prog = activeProgress();
        if (pr == null || def == null || prog == null) return;
        plugin.classManager().flushPlaytime(pr);
        String col = c(def);
        int max = plugin.settings().maxLevel;
        EvolutionDefinition first = plugin.registry().evolution(prog.firstEvolution);
        EvolutionDefinition fin = plugin.registry().evolution(prog.finalEvolution);

        // class + abilities
        Lore cl = new Lore().add("<gray>" + def.role()).blank().add("<gold>Abilities");
        for (SkillInfo p : def.passives()) cl.add(line(p, prog.level, col) + " <dark_gray>[passive]");
        for (SkillInfo s : def.baseSkills()) cl.add(line(s, prog.level, col));
        cl.add(line(def.baseUltimate(), prog.level, col) + " <gold>[ultimate]");
        if (first != null) {
            for (SkillInfo s : first.skills()) cl.add(line(s, prog.level, col));
            cl.add(prog.level >= plugin.settings().finalEvolutionLevel && fin != null
                    ? "<green>\u2714 " + col + fin.ultimate() + " <gold>[final ultimate]"
                    : "<green>\u2714 " + col + first.ultimate() + " <gold>[ultimate]");
        }
        set(slot("class", 13), icon("classes", def.id(), col + "<bold>" + def.name(), cl, true));

        // level
        Lore ll = new Lore().add("<gray>Level: <white>" + prog.level + "<gray>/" + max)
                .add("<gray>Total EXP earned: <white>" + num(prog.totalExp));
        set(slot("level", 20), icon("buttons", "selected", col + "Level " + prog.level, ll, false));

        // exp
        long need = plugin.classManager().curve().expToNext(prog.level);
        Lore el = new Lore();
        if (need == 0) {
            el.add(Lore.bar(1, 20, "<gold>", "<dark_gray>")).add("<gold>Maximum level reached");
        } else {
            double f = (double) prog.exp / need;
            el.add(Lore.bar(f, 20, col, "<dark_gray>"))
                    .add("<gray>" + num(prog.exp) + " <dark_gray>/ <gray>" + num(need) + " <dark_gray>(" + Math.round(f * 100) + "%)")
                    .blank().add("<gray>Class EXP is separate from Minecraft XP.");
        }
        set(slot("exp", 22), icon("buttons", "unlocked", col + "Class EXP", el, false));

        // evolution
        Lore vl = new Lore();
        if (fin != null) vl.add("<gray>Final: " + col + fin.name()).add("<gray>Path: " + col + (first == null ? "?" : first.name()));
        else if (first != null) vl.add("<gray>Evolution: " + col + first.name()).blank()
                .add("<gray>Final evolution at level <white>" + plugin.settings().finalEvolutionLevel);
        else vl.add("<gray>No evolution yet").blank().add("<gray>First evolution at level <white>" + plugin.settings().firstEvolutionLevel);
        vl.blank().add("<yellow>Click to open the evolution tree");
        String evoIcon = fin != null ? fin.id() : first != null ? first.id() : null;
        set(slot("evolution", 24), evoIcon != null
                ? icon("evolutions", evoIcon, "<gold>Evolution", vl, true)
                : icon("buttons", "evolutions", "<gold>Evolution", vl, false), click -> {
            gui.sound(player, "click");
            gui.openEvolutions(player);
        });

        // mechanic
        Lore ml = new Lore().wrap("<gray>", def.mechanicDescription());
        ml.blank().add("<dark_gray>The meter itself becomes active together with skills.");
        set(slot("mechanic", 38), icon("skills", "passive", col + def.mechanicName(), ml, false));

        // statistics
        Lore sl = new Lore()
                .add("<gray>Mobs defeated: <white>" + num(prog.mobsKilled))
                .add("<gray>Elite mobs: <white>" + num(prog.elitesKilled))
                .add("<gray>Bosses: <white>" + num(prog.bossesKilled))
                .add("<gray>Dungeon bosses: <white>" + num(prog.dungeonBossesKilled))
                .add("<gray>Ability uses: <white>" + num(prog.totalAbilityUses()))
                .add("<gray>Class playtime: <white>" + duration(prog.playtimeSeconds));
        set(slot("stats", 40), icon("buttons", "info", "<gold>Class Statistics", sl, false));

        // title
        Lore tl = new Lore().add("<gray>Selected: <white>" + titleName(pr.selectedTitle))
                .add("<gray>Unlocked: <white>" + pr.titles.size())
                .blank().add("<dark_gray>Title selection arrives in an upcoming update.");
        set(slot("title", 42), icon("titles", pr.selectedTitle == null ? "unlocked" : "selected", "<gold>Class Title", tl, pr.selectedTitle != null));

        set(slot("select", 45), icon("buttons", "select", "<gold>Change Class",
                new Lore().wrap("<gray>", "Switch class. Progress in every class is kept."), false), click -> {
            gui.sound(player, "click");
            gui.openClassSelect(player);
        });
        back(slot("back", 49), () -> gui.openHub(player));
    }
}
