package net.asuramc.asuraclass.gui;

import net.asuramc.asuraclass.AsuraClassPlugin;
import net.asuramc.asuraclass.classmanager.PlayerProfile;
import net.asuramc.asuraclass.gui.menus.ClassSelectMenu;
import net.asuramc.asuraclass.gui.menus.EvolutionMenu;
import net.asuramc.asuraclass.gui.menus.HubMenu;
import net.asuramc.asuraclass.gui.menus.InfoMenu;
import net.asuramc.asuraclass.gui.menus.ProfileMenu;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

/** Entry points for opening menus and the loaded theme. */
public final class GuiManager {
    private final AsuraClassPlugin plugin;
    private volatile GuiTheme theme;

    public GuiManager(AsuraClassPlugin plugin, FileConfiguration guiCfg) {
        this.plugin = plugin;
        this.theme = new GuiTheme(plugin, guiCfg);
    }

    /** @throws IllegalArgumentException if gui.yml is unusable (old theme stays active). */
    public void reload(FileConfiguration guiCfg) {
        this.theme = new GuiTheme(plugin, guiCfg);
    }

    public GuiTheme theme() {
        return theme;
    }

    public void sound(Player p, String key) {
        String s = theme.sound(key);
        if (!s.isEmpty()) plugin.fx().sound(p, s, 0.6f, 1f);
    }

    /** True if the player currently has one of our menus open. */
    public static boolean hasMenuOpen(Player p) {
        Inventory top = p.getOpenInventory().getTopInventory();
        return top.getHolder(false) instanceof Menu;
    }

    public boolean ensureProfile(Player p) {
        PlayerProfile pr = plugin.classManager().profile(p);
        if (pr == null) {
            plugin.messages().send(p, "general.data-not-loaded");
            return false;
        }
        return true;
    }

    public void openHub(Player p) {
        if (!ensureProfile(p)) return;
        PlayerProfile pr = plugin.classManager().profile(p);
        if (pr.activeClass == null) {
            plugin.messages().send(p, "general.no-class");
            openClassSelect(p);
            return;
        }
        new HubMenu(plugin, p).open();
    }

    public void openClassSelect(Player p) {
        if (ensureProfile(p)) new ClassSelectMenu(plugin, p).open();
    }

    public void openProfile(Player p) {
        if (!ensureProfile(p)) return;
        if (plugin.classManager().profile(p).activeClass == null) {
            openClassSelect(p);
            return;
        }
        new ProfileMenu(plugin, p).open();
    }

    public void openEvolutions(Player p) {
        if (!ensureProfile(p)) return;
        if (plugin.classManager().profile(p).activeClass == null) {
            openClassSelect(p);
            return;
        }
        new EvolutionMenu(plugin, p).open();
    }

    public void openInfo(Player p, String classId) {
        if (!ensureProfile(p)) return;
        if (plugin.registry().get(classId) == null) return;
        new InfoMenu(plugin, p, classId).open();
    }
}
