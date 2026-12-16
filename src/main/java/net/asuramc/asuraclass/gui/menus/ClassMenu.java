package net.asuramc.asuraclass.gui.menus;

import net.asuramc.asuraclass.AsuraClassPlugin;
import net.asuramc.asuraclass.classmanager.ClassDefinition;
import net.asuramc.asuraclass.classmanager.ClassProgress;
import net.asuramc.asuraclass.classmanager.EvolutionDefinition;
import net.asuramc.asuraclass.classmanager.PlayerProfile;
import net.asuramc.asuraclass.gui.Lore;
import net.asuramc.asuraclass.gui.Menu;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Shared helpers for the class menus. */
abstract class ClassMenu extends Menu {
    protected ClassMenu(AsuraClassPlugin plugin, Player player) {
        super(plugin, player);
    }

    protected PlayerProfile profile() {
        return plugin.classManager().profile(player);
    }

    protected ClassDefinition activeDef() {
        PlayerProfile p = profile();
        return p == null ? null : plugin.registry().get(p.activeClass);
    }

    protected ClassProgress activeProgress() {
        PlayerProfile p = profile();
        return p == null ? null : p.active();
    }

    /** MiniMessage colour tag for a class. */
    protected static String c(ClassDefinition d) {
        return "<" + d.colorHex() + ">";
    }

    protected ItemStack icon(String group, String name, String title, Lore lore, boolean glow) {
        var b = gui.theme().builder(player, group, name).name(title).glow(glow);
        if (lore != null) b.lore(lore.build());
        return b.build();
    }

    protected void back(int slot, Runnable target) {
        set(slot, icon("buttons", "back", "<gray>Back", new Lore().add("<dark_gray>Return to the previous menu"), false), click -> {
            gui.sound(player, "back");
            target.run();
        });
    }

    protected void close(int slot) {
        set(slot, icon("buttons", "close", "<red>Close", null, false), click -> player.closeInventory());
    }

    protected String titleName(String titleId) {
        if (titleId == null) return "None";
        EvolutionDefinition e = plugin.registry().evolution(titleId);
        return e == null ? titleId : e.name();
    }

    protected static String duration(long seconds) {
        long h = seconds / 3600, m = (seconds % 3600) / 60;
        return h > 0 ? h + "h " + m + "m" : m + "m";
    }

    protected static String num(long n) {
        return String.format("%,d", n);
    }
}
