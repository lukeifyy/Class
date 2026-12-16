package net.asuramc.asuraclass.gui.menus;

import net.asuramc.asuraclass.AsuraClassPlugin;
import net.asuramc.asuraclass.classmanager.ClassDefinition;
import net.asuramc.asuraclass.classmanager.EvolutionDefinition;
import net.asuramc.asuraclass.classmanager.SkillInfo;
import net.asuramc.asuraclass.gui.Lore;
import org.bukkit.entity.Player;

import java.util.List;

/** Read-only information about any class. */
public final class InfoMenu extends ClassMenu {
    private final String classId;

    public InfoMenu(AsuraClassPlugin plugin, Player player, String classId) {
        super(plugin, player);
        this.classId = classId;
    }

    @Override
    protected String menuKey() {
        return "info";
    }

    @Override
    protected String classKey() {
        return classId;
    }

    @Override
    protected String plainTitle() {
        return "Class Information";
    }

    @Override
    protected void render() {
        ClassDefinition def = plugin.registry().get(classId);
        if (def == null) return;
        String col = c(def);

        set(slot("icon", 4), icon("classes", def.id(), col + "<bold>" + def.name(), new Lore().add("<gray>" + def.role()), true));
        set(slot("description", 20), icon("buttons", "info", "<gold>Description", new Lore().wrap("<gray>", def.description()), false));

        Lore p = new Lore();
        for (SkillInfo s : def.passives()) {
            p.add(col + s.name() + " <dark_gray>(Lv " + s.unlockLevel() + ")").wrap("<gray>  ", s.description()).blank();
        }
        p.add("<dark_gray>Passives are enhanced at level 40.");
        set(slot("passives", 22), icon("skills", "passive", "<gold>Passive Abilities", p, false));

        set(slot("mechanic", 24), icon("buttons", "selected", col + def.mechanicName(),
                new Lore().add("<gold>Class mechanic").wrap("<gray>", def.mechanicDescription()), false));

        Lore sk = new Lore();
        for (SkillInfo s : def.baseSkills()) sk.add("<gray>Lv " + s.unlockLevel() + ": " + col + s.name());
        sk.add("<gray>Lv " + def.baseUltimate().unlockLevel() + ": <gold>" + def.baseUltimate().name() + " <dark_gray>(ultimate)");
        set(slot("skills", 40), icon("buttons", "skills", "<gold>Base Skills", sk, false));

        List<EvolutionDefinition> firsts = def.firstEvolutions();
        String[] keys = {"evolution_a", "evolution_b"};
        int[] defaults = {38, 42};
        for (int i = 0; i < firsts.size() && i < 2; i++) {
            EvolutionDefinition e = firsts.get(i);
            Lore l = new Lore().wrap("<gray>", e.description()).blank();
            for (SkillInfo s : e.skills()) l.add("<gray>Lv " + s.unlockLevel() + ": " + col + s.name());
            l.add("<gray>Ultimate: <gold>" + e.ultimate()).blank().add("<gold>Final evolutions (Lv " + plugin.settings().finalEvolutionLevel + ")");
            for (EvolutionDefinition f : def.finalsOf(e.id())) l.add(col + f.name() + " <dark_gray>- " + f.ultimate());
            set(slot(keys[i], defaults[i]), icon("evolutions", e.id(), col + e.name(), l, false));
        }
        back(slot("back", 49), () -> {
            if (plugin.classManager().profile(player) != null && plugin.classManager().profile(player).activeClass != null) gui.openHub(player);
            else gui.openClassSelect(player);
        });
    }
}
