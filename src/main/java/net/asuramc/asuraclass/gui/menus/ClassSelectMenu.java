package net.asuramc.asuraclass.gui.menus;

import net.asuramc.asuraclass.AsuraClassPlugin;
import net.asuramc.asuraclass.classmanager.ClassDefinition;
import net.asuramc.asuraclass.classmanager.ClassManager.SwitchResult;
import net.asuramc.asuraclass.classmanager.ClassProgress;
import net.asuramc.asuraclass.classmanager.EvolutionDefinition;
import net.asuramc.asuraclass.classmanager.PlayerProfile;
import net.asuramc.asuraclass.gui.Lore;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import java.util.ArrayList;
import java.util.List;

/** Starting class selection and switching. Left click = choose, right click = information. */
public final class ClassSelectMenu extends ClassMenu {
    private static final List<Integer> DEFAULT_SLOTS = List.of(18, 20, 22, 24, 26, 36, 38, 40, 42, 44);

    public ClassSelectMenu(AsuraClassPlugin plugin, Player player) {
        super(plugin, player);
    }

    @Override
    protected String menuKey() {
        return "class_select";
    }

    @Override
    protected String plainTitle() {
        return "Choose Your Class";
    }

    @Override
    protected void render() {
        PlayerProfile pr = profile();
        List<Integer> slots = gui.theme().slots(menuKey(), "classes", DEFAULT_SLOTS);
        List<ClassDefinition> defs = new ArrayList<>(plugin.registry().classes());

        set(slot("header", 4), icon("buttons", "info", "<gold><bold>Choose Your Path",
                new Lore().wrap("<gray>", "Every class keeps its own level, evolution and titles - you can return to any class later.")
                        .blank().add("<yellow>Left click <gray>to choose").add("<yellow>Right click <gray>for details"), false));

        for (int i = 0; i < defs.size() && i < slots.size(); i++) {
            ClassDefinition def = defs.get(i);
            String col = c(def);
            ClassProgress prog = pr.progress(def.id());
            boolean active = def.id().equals(pr.activeClass);
            Lore l = new Lore().add("<gray>" + def.role()).blank().wrap("<gray>", def.description());
            l.blank().add("<gray>Mechanic: " + col + def.mechanicName());
            if (prog != null) {
                EvolutionDefinition e = plugin.registry().evolution(prog.finalEvolution != null ? prog.finalEvolution : prog.firstEvolution);
                l.blank().add("<gray>Your level: <white>" + prog.level + (e == null ? "" : " <dark_gray>| " + col + e.name()));
            }
            l.blank();
            if (active) l.add("<green>\u2714 Current class");
            else {
                l.add(prog == null ? "<yellow>Left click to choose" : "<yellow>Left click to switch <gray>(progress kept)");
                l.add("<gray>Right click for details");
            }
            set(slots.get(i), icon("classes", def.id(), col + "<bold>" + def.name(), l, active), click -> {
                if (click == ClickType.RIGHT || click == ClickType.SHIFT_RIGHT) {
                    gui.sound(player, "click");
                    gui.openInfo(player, def.id());
                } else if (!active) {
                    gui.sound(player, "click");
                    confirm(def, prog != null);
                }
            });
        }
        back(slot("back", 49), () -> gui.openHub(player));
    }

    private void confirm(ClassDefinition def, boolean switching) {
        String col = c(def);
        Lore l = new Lore().add("<gray>" + def.role()).blank();
        l.wrap("<gray>", switching ? "You will switch to this class. Your level, evolution and titles in every class are kept."
                : "You will become a " + def.name() + ". You can switch to other classes later.");
        new ConfirmMenu(plugin, player, switching ? "Switch Class?" : "Choose Class?",
                gui.theme().icon("classes", def.id()), col + "<bold>" + def.name(), l, def.id(), () -> apply(def, switching),
                () -> new ClassSelectMenu(plugin, player).open()).open();
    }

    private void apply(ClassDefinition def, boolean switching) {
        SwitchResult r = plugin.classManager().selectClass(player, def.id());
        TagResolver tr = TagResolver.resolver(Placeholder.unparsed("class", def.name()),
                Placeholder.styling("class_color", def.color()),
                Placeholder.unparsed("seconds", Long.toString(plugin.classManager().cooldownLeft(player.getUniqueId()))));
        switch (r) {
            case OK_NEW -> {
                plugin.messages().send(player, "class.selected", tr);
                gui.sound(player, "confirm");
                gui.openProfile(player);
            }
            case OK_SWITCHED -> {
                plugin.messages().send(player, "class.switched", tr);
                gui.sound(player, "confirm");
                gui.openProfile(player);
            }
            case ALREADY_ACTIVE -> plugin.messages().send(player, "class.already", tr);
            case NO_PERMISSION -> plugin.messages().send(player, "class.no-class-permission", tr);
            case DISABLED -> plugin.messages().send(player, "class.switch-disabled", tr);
            case COOLDOWN -> plugin.messages().send(player, "class.switch-cooldown", tr);
            case IN_COMBAT -> plugin.messages().send(player, "class.switch-combat", tr);
            case WORLD_BLOCKED -> plugin.messages().send(player, "class.switch-world", tr);
            case BLOCKED -> plugin.messages().send(player, "class.switch-blocked", tr);
            case UNKNOWN_CLASS -> plugin.messages().send(player, "general.unknown-class", Placeholder.unparsed("name", def.id()));
        }
        if (r != SwitchResult.OK_NEW && r != SwitchResult.OK_SWITCHED) gui.sound(player, "deny");
    }
}
