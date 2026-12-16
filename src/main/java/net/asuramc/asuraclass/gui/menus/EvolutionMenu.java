package net.asuramc.asuraclass.gui.menus;

import net.asuramc.asuraclass.AsuraClassPlugin;
import net.asuramc.asuraclass.classmanager.ClassDefinition;
import net.asuramc.asuraclass.classmanager.ClassProgress;
import net.asuramc.asuraclass.classmanager.EvolutionDefinition;
import net.asuramc.asuraclass.classmanager.SkillInfo;
import net.asuramc.asuraclass.evolution.EvolutionService;
import net.asuramc.asuraclass.gui.Lore;
import org.bukkit.entity.Player;

import java.util.List;

/** The full evolution tree of the active class, locked branches included. Choices are confirmed and permanent. */
public final class EvolutionMenu extends ClassMenu {
    private enum State { CHOSEN, AVAILABLE, LOCKED_LEVEL, CLOSED, PREVIEW }

    public EvolutionMenu(AsuraClassPlugin plugin, Player player) {
        super(plugin, player);
    }

    @Override
    protected String menuKey() {
        return "evolutions";
    }

    @Override
    protected String classKey() {
        return profile() == null ? null : profile().activeClass;
    }

    @Override
    protected String plainTitle() {
        return "Evolution Tree";
    }

    @Override
    protected void render() {
        ClassDefinition def = activeDef();
        ClassProgress prog = activeProgress();
        if (def == null || prog == null) return;
        String col = c(def);
        var settings = plugin.settings();

        set(slot("root", 4), icon("classes", def.id(), col + "<bold>" + def.name(),
                new Lore().add("<gray>Level: <white>" + prog.level).add("<gray>Starting class"), true));

        List<EvolutionDefinition> firsts = def.firstEvolutions();
        String[] fk = {"first_a", "first_b"};
        int[] fd = {20, 24};
        String[][] ck = {{"final_a1", "final_a2"}, {"final_b1", "final_b2"}};
        int[][] cd = {{37, 39}, {41, 43}};

        for (int i = 0; i < firsts.size() && i < 2; i++) {
            EvolutionDefinition f = firsts.get(i);
            State st;
            if (f.id().equals(prog.firstEvolution)) st = State.CHOSEN;
            else if (prog.firstEvolution != null) st = State.CLOSED;
            else if (prog.level >= settings.firstEvolutionLevel) st = State.AVAILABLE;
            else st = State.LOCKED_LEVEL;
            draw(slot(fk[i], fd[i]), def, f, st, settings.firstEvolutionLevel);

            List<EvolutionDefinition> finals = def.finalsOf(f.id());
            for (int j = 0; j < finals.size() && j < 2; j++) {
                EvolutionDefinition fin = finals.get(j);
                State fs;
                if (fin.id().equals(prog.finalEvolution)) fs = State.CHOSEN;
                else if (prog.firstEvolution == null) fs = State.PREVIEW;
                else if (!prog.firstEvolution.equals(f.id()) || prog.finalEvolution != null) fs = State.CLOSED;
                else if (prog.level >= settings.finalEvolutionLevel) fs = State.AVAILABLE;
                else fs = State.LOCKED_LEVEL;
                draw(slot(ck[i][j], cd[i][j]), def, fin, fs, settings.finalEvolutionLevel);
            }
        }
        set(slot("info", 45), icon("buttons", "warning", "<red><bold>Permanent Choices",
                new Lore().wrap("<gray>", "Evolution choices can never be reversed or changed.").blank()
                        .add("<gray>First evolution: level <white>" + settings.firstEvolutionLevel)
                        .add("<gray>Final evolution: level <white>" + settings.finalEvolutionLevel), false));
        back(slot("back", 49), () -> gui.openHub(player));
    }

    private void draw(int slot, ClassDefinition def, EvolutionDefinition e, State st, int reqLevel) {
        String col = c(def);
        Lore l = new Lore().wrap("<gray>", e.description()).blank();
        for (SkillInfo s : e.skills()) l.add("<gray>Lv " + s.unlockLevel() + ": " + col + s.name());
        l.add("<gray>Ultimate: <gold>" + e.ultimate()).blank();
        switch (st) {
            case CHOSEN -> {
                l.add("<green>\u2714 Your chosen path");
                set(slot, icon("evolutions", e.id(), col + "<bold>" + e.name(), l, true));
            }
            case AVAILABLE -> {
                l.add("<yellow>Click to choose").add("<red>This choice is permanent!");
                set(slot, icon("evolutions", e.id(), col + "<bold>" + e.name(), l, false), click -> {
                    gui.sound(player, "click");
                    confirm(def, e);
                });
            }
            case LOCKED_LEVEL -> {
                l.add("<red>\u2716 Requires level " + reqLevel);
                set(slot, icon("evolutions", e.id(), "<gray>" + e.name(), l, false));
            }
            case PREVIEW -> {
                String parent = plugin.registry().evolution(e.parentId()).name();
                l.add("<dark_gray>Unlocked through " + parent + " at level " + reqLevel);
                set(slot, icon("evolutions", e.id(), "<gray>" + e.name(), l, false));
            }
            case CLOSED -> {
                l.add("<dark_gray>\u2716 Closed - you took another path");
                set(slot, icon("buttons", "locked", "<dark_gray>" + e.name(), l, false));
            }
        }
    }

    private void confirm(ClassDefinition def, EvolutionDefinition e) {
        String col = c(def);
        Lore l = new Lore().add("<red><bold>THIS CHOICE IS PERMANENT").wrap("<red>", "It can never be reversed, and the other path will be closed to this class forever.")
                .blank().wrap("<gray>", e.description()).blank().add("<gray>Ultimate: <gold>" + e.ultimate());
        new ConfirmMenu(plugin, player, "Confirm Evolution", gui.theme().icon("evolutions", e.id()),
                col + "<bold>Evolve into " + e.name() + "?", l, def.id(), () -> apply(e), () -> new EvolutionMenu(plugin, player).open()).open();
    }

    private void apply(EvolutionDefinition e) {
        EvolutionService.Result r = plugin.evolution().choose(player, e.id());
        switch (r) {
            case OK -> {
                gui.sound(player, "confirm");
                gui.openEvolutions(player);
            }
            case NOT_READY -> plugin.messages().send(player, "evolution.not-ready");
            case ALREADY_CHOSEN -> plugin.messages().send(player, "evolution.already-chosen");
            default -> plugin.messages().send(player, "evolution.invalid");
        }
        if (r != EvolutionService.Result.OK) gui.sound(player, "deny");
    }
}
