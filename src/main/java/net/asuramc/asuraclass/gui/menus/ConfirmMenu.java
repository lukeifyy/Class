package net.asuramc.asuraclass.gui.menus;

import net.asuramc.asuraclass.AsuraClassPlugin;
import net.asuramc.asuraclass.gui.IconSpec;
import net.asuramc.asuraclass.gui.Lore;
import org.bukkit.entity.Player;

/** Generic confirmation screen (3 rows). */
public final class ConfirmMenu extends ClassMenu {
    private final String plainTitle;
    private final IconSpec icon;
    private final String name;
    private final Lore lore;
    private final Runnable onConfirm;
    private final Runnable onCancel;
    private final String classId;

    public ConfirmMenu(AsuraClassPlugin plugin, Player player, String plainTitle, IconSpec icon, String name, Lore lore,
                       String classId, Runnable onConfirm, Runnable onCancel) {
        super(plugin, player);
        this.plainTitle = plainTitle;
        this.icon = icon;
        this.name = name;
        this.lore = lore;
        this.classId = classId;
        this.onConfirm = onConfirm;
        this.onCancel = onCancel;
    }

    @Override
    protected String menuKey() {
        return "confirm";
    }

    @Override
    protected String classKey() {
        return classId;
    }

    @Override
    protected String plainTitle() {
        return plainTitle;
    }

    @Override
    protected void render() {
        set(slot("icon", 13), gui.theme().builder(player, icon).name(name).lore(lore.build()).glow(true).build());
        set(slot("confirm", 11), icon("buttons", "confirm", "<green><bold>CONFIRM",
                new Lore().add("<gray>Click to confirm"), false), click -> {
            gui.sound(player, "confirm");
            player.closeInventory();
            onConfirm.run();
        });
        set(slot("cancel", 15), icon("buttons", "cancel", "<red><bold>CANCEL",
                new Lore().add("<gray>Go back without changes"), false), click -> {
            gui.sound(player, "back");
            onCancel.run();
        });
    }
}
