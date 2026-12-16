package net.asuramc.asuraclass.config;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;

/** Chat messages from messages.yml. */
public final class Messages {
    private final FileConfiguration cfg;
    private final String prefix;

    public Messages(FileConfiguration cfg) {
        this.cfg = cfg;
        this.prefix = cfg.getString("prefix", "[AsuraClass] ");
    }

    public String raw(String key) {
        return cfg.getString(key, "<red>Missing message: " + key);
    }

    public Component get(String key, TagResolver... r) {
        return Text.mm(prefix + raw(key), r);
    }

    public Component plain(String key, TagResolver... r) {
        return Text.mm(raw(key), r);
    }

    public void send(CommandSender to, String key, TagResolver... r) {
        to.sendMessage(get(key, r));
    }
}
