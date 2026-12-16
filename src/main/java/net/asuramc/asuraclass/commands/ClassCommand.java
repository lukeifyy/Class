package net.asuramc.asuraclass.commands;

import net.asuramc.asuraclass.AsuraClassPlugin;
import net.asuramc.asuraclass.classmanager.ClassDefinition;
import net.asuramc.asuraclass.classmanager.PlayerProfile;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** /class and its sub commands. */
public final class ClassCommand implements TabExecutor {
    private static final List<String> SUBS = List.of("profile", "skills", "quests", "titles", "select", "info", "evolutions", "gui", "pack");
    private final AsuraClassPlugin plugin;

    public ClassCommand(AsuraClassPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            plugin.messages().send(sender, "general.players-only");
            return true;
        }
        if (args.length == 0) {
            plugin.gui().openHub(p);
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "profile" -> plugin.gui().openProfile(p);
            case "select" -> plugin.gui().openClassSelect(p);
            case "evolutions", "evolution" -> plugin.gui().openEvolutions(p);
            case "skills", "quests", "titles" -> plugin.messages().send(p, "general.coming-later");
            case "info" -> {
                String id = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : null;
                if (id == null) {
                    PlayerProfile pr = plugin.classManager().profile(p);
                    id = pr == null ? null : pr.activeClass;
                }
                if (id == null || plugin.registry().get(id) == null) {
                    if (args.length > 1) plugin.messages().send(p, "general.unknown-class", Placeholder.unparsed("name", args[1]));
                    else plugin.gui().openClassSelect(p);
                } else plugin.gui().openInfo(p, id);
            }
            case "gui" -> guiMode(p, args);
            case "pack" -> {
                if (plugin.packs().send(p)) plugin.messages().send(p, "gui.pack-sent");
                else plugin.messages().send(p, "gui.pack-unavailable");
            }
            default -> plugin.gui().openHub(p);
        }
        return true;
    }

    private void guiMode(Player p, String[] args) {
        PlayerProfile pr = plugin.classManager().profile(p);
        if (pr == null) {
            plugin.messages().send(p, "general.data-not-loaded");
            return;
        }
        if (args.length < 2) {
            plugin.messages().send(p, "gui.mode-invalid");
            return;
        }
        PlayerProfile.GuiPref pref;
        try {
            pref = PlayerProfile.GuiPref.valueOf(args[1].toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            plugin.messages().send(p, "gui.mode-invalid");
            return;
        }
        pr.guiPref = pref;
        pr.dirty = true;
        plugin.messages().send(p, "gui.mode-set", Placeholder.unparsed("mode", pref.name().toLowerCase(Locale.ROOT)));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String s : SUBS) if (s.startsWith(args[0].toLowerCase(Locale.ROOT))) out.add(s);
        } else if (args.length == 2 && args[0].equalsIgnoreCase("info")) {
            for (ClassDefinition d : plugin.registry().classes()) if (d.id().startsWith(args[1].toLowerCase(Locale.ROOT))) out.add(d.id());
        } else if (args.length == 2 && args[0].equalsIgnoreCase("gui")) {
            for (String s : List.of("auto", "pack", "plain")) if (s.startsWith(args[1].toLowerCase(Locale.ROOT))) out.add(s);
        }
        return out;
    }
}
