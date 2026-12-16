package net.asuramc.asuraclass.config;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/** MiniMessage helpers. Item text never inherits vanilla's default italics. */
public final class Text {
    public static final MiniMessage MM = MiniMessage.miniMessage();

    private Text() {}

    public static Component mm(String s, TagResolver... resolvers) {
        return MM.deserialize(s, resolvers);
    }

    /** For item names / lore: italics off unless the text explicitly turns them on. */
    public static Component item(String s, TagResolver... resolvers) {
        return MM.deserialize(s, resolvers).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }
}
