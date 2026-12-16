package net.asuramc.asuraclass.gui;

import net.asuramc.asuraclass.AsuraClassPlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;

/** Base class for every menu. The menu object is the inventory holder, so clicks route back to it safely. */
public abstract class Menu implements InventoryHolder {
    @FunctionalInterface
    public interface Action {
        void run(ClickType click);
    }

    protected final AsuraClassPlugin plugin;
    protected final GuiManager gui;
    protected final Player player;
    private Inventory inventory;
    private final Map<Integer, Action> actions = new HashMap<>();
    private long lastClick;

    protected Menu(AsuraClassPlugin plugin, Player player) {
        this.plugin = plugin;
        this.gui = plugin.gui();
        this.player = player;
    }

    /** Key used in gui.yml (menus.<key>, backgrounds.<key>). */
    protected abstract String menuKey();

    /** Class id for class-coloured background variants, or null. */
    protected String classKey() {
        return null;
    }

    protected abstract String plainTitle();

    protected abstract void render();

    protected int rows() {
        return gui.theme().rows(menuKey());
    }

    public void open() {
        inventory = Bukkit.createInventory(this, rows() * 9, gui.theme().title(player, menuKey(), classKey(), plainTitle()));
        rebuild();
        player.openInventory(inventory);
    }

    /** Redraws the contents of the already-open inventory. */
    public void refresh() {
        if (inventory != null) rebuild();
    }

    private void rebuild() {
        inventory.clear();
        actions.clear();
        // With the pack, the background art fills the screen. Without it, fill gaps so the menu does not look broken.
        if (!plugin.packs().usePack(player) && gui.theme().fallbackEnabled()) {
            ItemStack f = new ItemBuilder(new IconSpec(null, gui.theme().filler()), false).name("<dark_gray> ").hideTooltip().build();
            for (int i = 0; i < inventory.getSize(); i++) inventory.setItem(i, f);
        }
        render();
    }

    protected int slot(String key, int def) {
        return gui.theme().slot(menuKey(), key, def);
    }

    protected void set(int slot, ItemStack item, Action action) {
        if (slot < 0 || slot >= inventory.getSize()) return;
        inventory.setItem(slot, item);
        if (action != null) actions.put(slot, action);
        else actions.remove(slot);
    }

    protected void set(int slot, ItemStack item) {
        set(slot, item, null);
    }

    /** Called by the listener (the event has already been cancelled). */
    public void handleClick(int rawSlot, ClickType click) {
        if (rawSlot < 0 || inventory == null || rawSlot >= inventory.getSize()) return;
        long now = System.currentTimeMillis();
        if (now - lastClick < 120) return;   // swallow double clicks
        lastClick = now;
        Action a = actions.get(rawSlot);
        if (a != null) a.run(click);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
