package net.asuramc.asuraclass.listeners;

import net.asuramc.asuraclass.AsuraClassPlugin;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerResourcePackStatusEvent;

public final class PackListener implements Listener {
    private final AsuraClassPlugin plugin;

    public PackListener(AsuraClassPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onStatus(PlayerResourcePackStatusEvent e) {
        plugin.packs().onStatus(e.getPlayer(), e.getStatus());
    }
}
