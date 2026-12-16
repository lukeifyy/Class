package net.asuramc.asuraclass.gui.menus;

import net.asuramc.asuraclass.AsuraClassPlugin;
import net.asuramc.asuraclass.classmanager.ClassDefinition;
import net.asuramc.asuraclass.classmanager.ClassProgress;
import net.asuramc.asuraclass.classmanager.EvolutionDefinition;
import net.asuramc.asuraclass.gui.Lore;
import org.bukkit.entity.Player;

/** Main /class menu: six sections around a class banner. */
public final class HubMenu extends ClassMenu {
    public HubMenu(AsuraClassPlugin plugin, Player player) {
        super(plugin, player);
    }

    @Override
    protected String menuKey() {
        return "hub";
    }

    @Override
    protected String plainTitle() {
        return "Class Menu";
    }

    @Override
    protected void render() {
        ClassDefinition def = activeDef();
        ClassProgress prog = activeProgress();
        if (def == null || prog == null) return;
        String col = c(def);

        Lore banner = new Lore().add("<gray>" + def.role());
        banner.blank().add("<gray>Level: <white>" + prog.level + "<gray>/" + plugin.settings().maxLevel);
        EvolutionDefinition evo = plugin.registry().evolution(prog.finalEvolution != null ? prog.finalEvolution : prog.firstEvolution);
        banner.add("<gray>Evolution: " + (evo == null ? "<dark_gray>None yet" : col + evo.name()));
        set(slot("banner", 4), icon("classes", def.id(), col + "<bold>" + def.name(), banner, true));

        set(slot("profile", 20), icon("buttons", "profile", "<gold>Class Profile",
                new Lore().wrap("<gray>", "Level, EXP, abilities, statistics and your selected title."), false), click -> {
            gui.sound(player, "click");
            gui.openProfile(player);
        });
        set(slot("skills", 22), icon("buttons", "skills", "<gold>Skills",
                new Lore().wrap("<gray>", "Your active skills and ultimate.").blank().add("<dark_gray>Available in an upcoming update."), false), click -> later());
        set(slot("evolutions", 24), icon("buttons", "evolutions", "<gold>Evolutions",
                new Lore().wrap("<gray>", "The full evolution tree. Evolution choices are permanent."), false), click -> {
            gui.sound(player, "click");
            gui.openEvolutions(player);
        });
        set(slot("quests", 38), icon("buttons", "quests", "<gold>Quests",
                new Lore().wrap("<gray>", "Story quests, daily quests and weekly challenges.").blank().add("<dark_gray>Available in an upcoming update."), false), click -> later());
        set(slot("titles", 40), icon("buttons", "titles", "<gold>Titles",
                new Lore().wrap("<gray>", "Titles unlocked through evolution.").blank().add("<dark_gray>Available in an upcoming update."), false), click -> later());
        set(slot("info", 42), icon("buttons", "info", "<gold>Class Information",
                new Lore().wrap("<gray>", "Role, passives, mechanic and evolutions of " + def.name() + "."), false), click -> {
            gui.sound(player, "click");
            gui.openInfo(player, def.id());
        });
        set(slot("select", 45), icon("buttons", "select", "<gold>Change Class",
                new Lore().wrap("<gray>", "Switch to another starting class. Your progress in every class is kept."), false), click -> {
            gui.sound(player, "click");
            gui.openClassSelect(player);
        });
        close(slot("close", 49));
    }

    private void later() {
        gui.sound(player, "deny");
        plugin.messages().send(player, "general.coming-later");
    }
}
