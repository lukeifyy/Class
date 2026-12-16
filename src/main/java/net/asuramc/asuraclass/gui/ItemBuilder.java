package net.asuramc.asuraclass.gui;

import net.asuramc.asuraclass.config.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

/** Builds menu items: item_model for pack users, vanilla material otherwise. Text is MiniMessage. */
public final class ItemBuilder {
    private final IconSpec spec;
    private final boolean pack;
    private Component name;
    private final List<Component> lore = new ArrayList<>();
    private boolean glow;
    private boolean hideTooltip;

    ItemBuilder(IconSpec spec, boolean pack) {
        this.spec = spec;
        this.pack = pack;
    }

    public ItemBuilder name(String mm) {
        this.name = Text.item(mm);
        return this;
    }

    public ItemBuilder lore(List<String> lines) {
        for (String l : lines) lore.add(Text.item(l));
        return this;
    }

    public ItemBuilder glow(boolean g) {
        this.glow = g;
        return this;
    }

    public ItemBuilder hideTooltip() {
        this.hideTooltip = true;
        return this;
    }

    public ItemStack build() {
        ItemStack item = new ItemStack(spec.fallback());
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        if (pack && spec.model() != null) meta.setItemModel(spec.model());
        if (name != null) meta.displayName(name);
        if (!lore.isEmpty()) meta.lore(lore);
        meta.addItemFlags(ItemFlag.values());
        if (glow) meta.setEnchantmentGlintOverride(true);
        if (hideTooltip) meta.setHideTooltip(true);
        item.setItemMeta(meta);
        return item;
    }
}
