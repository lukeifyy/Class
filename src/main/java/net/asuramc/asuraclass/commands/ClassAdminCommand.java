package net.asuramc.asuraclass.commands;

import net.asuramc.asuraclass.AsuraClassPlugin;
import net.asuramc.asuraclass.classmanager.ClassProgress;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** /classadmin. Works on online and (cached) offline players. */
public final class ClassAdminCommand implements TabExecutor {
    private static final List<String> SUBS = List.of("reload", "setlevel", "setclass", "reset", "giveexp", "unlocktitle");
    private final AsuraClassPlugin plugin;
    private final Map<String, Long> pendingReset = new ConcurrentHashMap<>();

    public ClassAdminCommand(AsuraClassPlugin plugin) {
        this.plugin = plugin;
    }

    private boolean perm(CommandSender s) {
        if (s.hasPermission("asuraclass.admin")) return true;
        plugin.messages().send(s, "general.no-permission");
        return false;
    }

    private void usage(CommandSender s, String u) {
        plugin.messages().send(s, "admin.usage", Placeholder.unparsed("usage", u));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] a) {
        if (!perm(sender)) return true;
        if (a.length == 0) {
            usage(sender, "/classadmin <" + String.join("|", SUBS) + ">");
            return true;
        }
        var m = plugin.messages();
        var cm = plugin.classManager();
        switch (a[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> {
                try {
                    plugin.reloadAll();
                    m.send(sender, "general.reloaded");
                } catch (Exception e) {
                    plugin.getLogger().warning("Reload failed: " + e);
                    m.send(sender, "general.reload-failed", Placeholder.unparsed("error", String.valueOf(e.getMessage())));
                }
            }
            case "setlevel" -> {
                if (a.length < 4) {
                    usage(sender, "/classadmin setlevel <player> <class> <level>");
                    return true;
                }
                String cid = classId(sender, a[2]);
                Integer lvl = integer(sender, a[3]);
                if (cid == null || lvl == null) return true;
                int fl = lvl;
                cm.editByName(a[1], p -> cm.setLevel(p, cid, fl), ok -> result(sender, ok, a[1], "admin.set-level",
                        Placeholder.unparsed("player", a[1]), Placeholder.unparsed("class", cid), Placeholder.unparsed("level", Integer.toString(fl))));
            }
            case "setclass" -> {
                if (a.length < 3) {
                    usage(sender, "/classadmin setclass <player> <class>");
                    return true;
                }
                String cid = classId(sender, a[2]);
                if (cid == null) return true;
                cm.editByName(a[1], p -> cm.activate(p, cid), ok -> result(sender, ok, a[1], "admin.set-class",
                        Placeholder.unparsed("player", a[1]), Placeholder.unparsed("class", cid)));
            }
            case "giveexp" -> {
                if (a.length < 4) {
                    usage(sender, "/classadmin giveexp <player> <class> <amount>");
                    return true;
                }
                String cid = classId(sender, a[2]);
                Integer amt = integer(sender, a[3]);
                if (cid == null || amt == null || amt <= 0) {
                    if (amt != null && amt <= 0) m.send(sender, "admin.bad-number", Placeholder.unparsed("value", a[3]));
                    return true;
                }
                long fa = amt;
                Player online = Bukkit.getPlayerExact(a[1]);
                if (online != null && cm.profile(online) != null) {
                    // online: use the full path so level-up feedback plays
                    var pr = cm.profile(online);
                    pr.progressOrCreate(cid);
                    cm.addExp(online, pr, cid, fa, net.asuramc.asuraclass.classmanager.ExpSource.ADMIN);
                    cm.save(pr);
                    result(sender, true, a[1], "admin.give-exp", Placeholder.unparsed("player", a[1]),
                            Placeholder.unparsed("class", cid), Placeholder.unparsed("amount", Long.toString(fa)));
                } else {
                    cm.editByName(a[1], p -> {
                        ClassProgress c = p.progressOrCreate(cid);
                        cm.applyExp(c, fa);
                        p.dirty = true;
                    }, ok -> result(sender, ok, a[1], "admin.give-exp", Placeholder.unparsed("player", a[1]),
                            Placeholder.unparsed("class", cid), Placeholder.unparsed("amount", Long.toString(fa))));
                }
            }
            case "unlocktitle" -> {
                if (a.length < 3) {
                    usage(sender, "/classadmin unlocktitle <player> <title>");
                    return true;
                }
                String title = a[2].toLowerCase(Locale.ROOT);
                if (plugin.registry().evolution(title) == null) {
                    m.send(sender, "admin.usage", Placeholder.unparsed("usage", "title must be an evolution id, e.g. sword_saint"));
                    return true;
                }
                cm.editByName(a[1], p -> {
                    p.titles.add(title);
                    p.dirty = true;
                }, ok -> result(sender, ok, a[1], "admin.unlock-title", Placeholder.unparsed("player", a[1]), Placeholder.unparsed("title", title)));
            }
            case "reset" -> {
                if (a.length < 2) {
                    usage(sender, "/classadmin reset <player> [confirm]");
                    return true;
                }
                String key = sender.getName() + ":" + a[1].toLowerCase(Locale.ROOT);
                Long t = pendingReset.get(key);
                boolean confirmed = a.length > 2 && a[2].equalsIgnoreCase("confirm") && t != null && System.currentTimeMillis() - t < 30_000;
                if (!confirmed) {
                    pendingReset.put(key, System.currentTimeMillis());
                    m.send(sender, "admin.reset-confirm", Placeholder.unparsed("player", a[1]));
                    return true;
                }
                pendingReset.remove(key);
                cm.editByName(a[1], cm::resetAll, ok -> result(sender, ok, a[1], "admin.reset-done", Placeholder.unparsed("player", a[1])));
            }
            default -> usage(sender, "/classadmin <" + String.join("|", SUBS) + ">");
        }
        return true;
    }

    private void result(CommandSender s, boolean ok, String name, String key, TagResolver... r) {
        if (ok) plugin.messages().send(s, key, r);
        else plugin.messages().send(s, "general.unknown-player", Placeholder.unparsed("name", name));
    }

    private String classId(CommandSender s, String raw) {
        String id = raw.toLowerCase(Locale.ROOT);
        if (plugin.registry().get(id) == null) {
            plugin.messages().send(s, "general.unknown-class", Placeholder.unparsed("name", raw));
            return null;
        }
        return id;
    }

    private Integer integer(CommandSender s, String raw) {
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            plugin.messages().send(s, "admin.bad-number", Placeholder.unparsed("value", raw));
            return null;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] a) {
        List<String> out = new ArrayList<>();
        if (!sender.hasPermission("asuraclass.admin")) return out;
        String last = a[a.length - 1].toLowerCase(Locale.ROOT);
        if (a.length == 1) {
            for (String s : SUBS) if (s.startsWith(last)) out.add(s);
        } else if (a.length == 2 && !a[0].equalsIgnoreCase("reload")) {
            for (Player p : Bukkit.getOnlinePlayers()) if (p.getName().toLowerCase(Locale.ROOT).startsWith(last)) out.add(p.getName());
        } else if (a.length == 3 && List.of("setlevel", "setclass", "giveexp").contains(a[0].toLowerCase(Locale.ROOT))) {
            plugin.registry().classes().forEach(d -> {
                if (d.id().startsWith(last)) out.add(d.id());
            });
        } else if (a.length == 3 && a[0].equalsIgnoreCase("unlocktitle")) {
            plugin.registry().evolutions().forEach(e -> {
                if (e.id().startsWith(last)) out.add(e.id());
            });
        } else if (a.length == 3 && a[0].equalsIgnoreCase("reset") && "confirm".startsWith(last)) {
            out.add("confirm");
        }
        return out;
    }
}
