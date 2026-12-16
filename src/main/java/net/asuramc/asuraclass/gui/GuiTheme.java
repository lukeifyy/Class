package net.asuramc.asuraclass.gui;

import net.asuramc.asuraclass.AsuraClassPlugin;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Everything artwork-related, read from gui.yml: background glyphs (rendered through the pack's font), icons,
 * slot layouts and sounds. Nothing here is hard-coded to a texture, so artists only edit the pack and gui.yml.
 */
public final class GuiTheme {
    public record Background(char glyph, int advance) {}

    private static final Key DEFAULT_FONT = Key.key("minecraft", "default");

    private final AsuraClassPlugin plugin;
    private final Key font;
    private final TextColor titleColor;
    private final int plainTitleMax;
    private final Material filler;
    private final boolean fallbackEnabled;
    private final char negBase, posBase;
    private final int bits;
    private final Map<String, Background> backgrounds = new HashMap<>();
    private final Map<String, IconSpec> icons = new HashMap<>();
    private final Map<String, Integer> rows = new HashMap<>();
    private final Map<String, ConfigurationSection> slotSections = new HashMap<>();
    private final Map<String, String> sounds = new HashMap<>();
    private final Set<String> warned = new HashSet<>();

    public GuiTheme(AsuraClassPlugin plugin, FileConfiguration cfg) {
        this.plugin = plugin;
        ConfigurationSection g = cfg.getConfigurationSection("gui");
        if (g == null) throw new IllegalArgumentException("gui.yml has no 'gui' section");
        Key f = Key.key(g.getString("font", "asura:gui"));
        this.font = f;
        TextColor tc = TextColor.fromHexString(g.getString("title-color", "#E8C872"));
        this.titleColor = tc == null ? NamedTextColor.GOLD : tc;
        this.plainTitleMax = Math.max(8, g.getInt("plain-title-max-length", 24));
        Material fm = Material.matchMaterial(g.getString("fallback.filler-material", "BLACK_STAINED_GLASS_PANE"));
        this.filler = fm == null ? Material.BLACK_STAINED_GLASS_PANE : fm;
        this.fallbackEnabled = g.getBoolean("fallback.enabled", true);
        this.negBase = first(g.getString("shift.negative-base", "\uF000"), '\uF000');
        this.posBase = first(g.getString("shift.positive-base", "\uF200"), '\uF200');
        this.bits = Math.max(1, Math.min(12, g.getInt("shift.bits", 9)));

        ConfigurationSection bs = g.getConfigurationSection("backgrounds");
        if (bs != null) {
            for (String k : bs.getKeys(false)) {
                String glyph = bs.getString(k + ".glyph", "");
                if (glyph.isEmpty()) continue;
                backgrounds.put(k, new Background(glyph.charAt(0), bs.getInt(k + ".advance", 177)));
            }
        }
        ConfigurationSection is = g.getConfigurationSection("icons");
        if (is != null) {
            for (String group : is.getKeys(false)) {
                ConfigurationSection gs = is.getConfigurationSection(group);
                if (gs == null) continue;
                for (String name : gs.getKeys(false)) {
                    ConfigurationSection e = gs.getConfigurationSection(name);
                    if (e == null) continue;
                    NamespacedKey model = null;
                    String m = e.getString("model", "");
                    if (!m.isBlank()) {
                        model = NamespacedKey.fromString(m.toLowerCase());
                        if (model == null) plugin.getLogger().warning("gui.yml: invalid model id '" + m + "' for icons." + group + "." + name);
                    }
                    Material mat = Material.matchMaterial(e.getString("fallback", "PAPER"));
                    if (mat == null || !mat.isItem()) {
                        plugin.getLogger().warning("gui.yml: invalid fallback material for icons." + group + "." + name);
                        mat = Material.PAPER;
                    }
                    icons.put(group + "." + name, new IconSpec(model, mat));
                }
            }
        }
        ConfigurationSection ms = g.getConfigurationSection("menus");
        if (ms != null) {
            for (String m : ms.getKeys(false)) {
                rows.put(m, Math.max(1, Math.min(6, ms.getInt(m + ".rows", 6))));
                ConfigurationSection sl = ms.getConfigurationSection(m + ".slots");
                if (sl != null) slotSections.put(m, sl);
            }
        }
        ConfigurationSection ss = g.getConfigurationSection("sounds");
        if (ss != null) for (String k : ss.getKeys(false)) sounds.put(k, ss.getString(k, ""));
    }

    private static char first(String s, char def) {
        return s == null || s.isEmpty() ? def : s.charAt(0);
    }

    // ------------------------------------------------------------------ layout
    public int rows(String menu) {
        return rows.getOrDefault(menu, 6);
    }

    public int slot(String menu, String key, int def) {
        ConfigurationSection s = slotSections.get(menu);
        return s == null ? def : s.getInt(key, def);
    }

    public List<Integer> slots(String menu, String key, List<Integer> def) {
        ConfigurationSection s = slotSections.get(menu);
        if (s == null || !s.isList(key)) return def;
        return s.getIntegerList(key);
    }

    public String sound(String key) {
        return sounds.getOrDefault(key, "");
    }

    // ------------------------------------------------------------------ icons
    public IconSpec icon(String group, String name) {
        IconSpec i = icons.get(group + "." + name);
        if (i == null) {
            if (warned.add(group + "." + name)) plugin.getLogger().warning("gui.yml has no icon 'icons." + group + "." + name + "' - using a paper item.");
            return new IconSpec(null, Material.PAPER);
        }
        return i;
    }

    public Material filler() {
        return filler;
    }

    public boolean fallbackEnabled() {
        return fallbackEnabled;
    }

    public ItemBuilder builder(Player viewer, IconSpec spec) {
        return new ItemBuilder(spec, plugin.packs().usePack(viewer));
    }

    public ItemBuilder builder(Player viewer, String group, String name) {
        return builder(viewer, icon(group, name));
    }

    // ------------------------------------------------------------------ titles
    /** Negative/positive space characters that move the text cursor by exactly {@code px} pixels. */
    public String shift(int px) {
        if (px == 0) return "";
        char base = px < 0 ? negBase : posBase;
        int n = Math.abs(px);
        int max = (1 << bits) - 1;
        StringBuilder sb = new StringBuilder();
        while (n > 0) {
            int chunk = Math.min(n, max);
            for (int b = bits - 1; b >= 0; b--) {
                if ((chunk & (1 << b)) != 0) sb.append((char) (base + (1 << b)));
            }
            n -= chunk;
        }
        return sb.toString();
    }

    public Background background(String menu, String classId) {
        if (classId != null) {
            Background b = backgrounds.get(menu + "_" + classId);
            if (b != null) return b;
        }
        return backgrounds.get(menu);
    }

    /**
     * Inventory title. In pack mode: [shift -8][background glyph][shift back][title text], so the artwork is
     * drawn over the whole container and the title text still sits in its normal place. Otherwise: short plain text.
     */
    public Component title(Player viewer, String menu, String classId, String plain) {
        if (plugin.packs().usePack(viewer)) {
            Background bg = background(menu, classId);
            if (bg != null) {
                String s = shift(-8) + bg.glyph() + shift(8 - bg.advance());
                Component glyphs = Component.text(s).font(font).color(NamedTextColor.WHITE);
                Component text = Component.text(plain).font(DEFAULT_FONT).color(titleColor);
                return Component.empty().append(glyphs).append(text);
            }
        }
        String p = plain.length() > plainTitleMax ? plain.substring(0, plainTitleMax) : plain;
        return Component.text(p).color(titleColor);
    }

    public List<String> backgroundKeys() {
        return new ArrayList<>(backgrounds.keySet());
    }
}
