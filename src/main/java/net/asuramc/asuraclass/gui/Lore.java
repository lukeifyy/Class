package net.asuramc.asuraclass.gui;

import java.util.ArrayList;
import java.util.List;

/** Small helper to assemble lore with word wrapping. */
public final class Lore {
    private final List<String> lines = new ArrayList<>();

    public Lore add(String mm) {
        lines.add(mm);
        return this;
    }

    public Lore blank() {
        lines.add("");
        return this;
    }

    /** Adds text wrapped to ~{@code width} characters, each line prefixed with {@code prefix}. */
    public Lore wrap(String prefix, String text, int width) {
        if (text == null || text.isBlank()) return this;
        StringBuilder cur = new StringBuilder();
        for (String w : text.split(" ")) {
            if (cur.length() + w.length() + 1 > width && cur.length() > 0) {
                lines.add(prefix + cur);
                cur.setLength(0);
            }
            if (cur.length() > 0) cur.append(' ');
            cur.append(w);
        }
        if (cur.length() > 0) lines.add(prefix + cur);
        return this;
    }

    public Lore wrap(String prefix, String text) {
        return wrap(prefix, text, 34);
    }

    public List<String> build() {
        return lines;
    }

    /** Text progress bar, e.g. ▰▰▰▱▱▱. */
    public static String bar(double frac, int len, String filled, String empty) {
        frac = Math.max(0, Math.min(1, frac));
        int f = (int) Math.round(frac * len);
        return filled + "\u25B0".repeat(f) + "</>" + empty + "\u25B1".repeat(len - f) + "</>";
    }
}
