package net.asuramc.asuraclass.listeners;

import net.asuramc.asuraclass.AsuraClassPlugin;
import net.asuramc.asuraclass.classmanager.PlayerProfile;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

public final class ConnectionListener implements Listener {
    private final AsuraClassPlugin plugin;

    public ConnectionListener(AsuraClassPlugin plugin) {
        this.plugin = plugin;
    }

    /** Loads the profile off the main thread before the player finishes logging in. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent e) {
        if (e.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) return;
        UUID id = e.getUniqueId();
        if (plugin.classManager().profile(id) != null) return; // previous session still closing; join handler reloads if needed
        try {
            PlayerProfile p = plugin.storage().load(id, e.getName()).get(15, TimeUnit.SECONDS);
            plugin.classManager().register(p);
            // another plugin may still deny this login: drop the profile if the player never appears
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (Bukkit.getPlayer(id) == null) plugin.classManager().unregister(id);
            }, 20L * 60);
        } catch (Exception ex) {
            plugin.getLogger().log(Level.SEVERE, "Could not load class data for " + e.getName(), ex);
            if (plugin.settings().kickOnLoadFailure) {
                e.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, plugin.messages().plain("general.load-failed"));
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        PlayerProfile profile = plugin.classManager().profile(p);
        if (profile != null) {
            ready(p, profile);
        } else {
            plugin.loadProfileLater(p);
        }
    }

    /** Called once a player's profile is available on the main thread. */
    public void ready(Player p, PlayerProfile profile) {
        profile.name = p.getName();
        profile.sessionStartMillis = System.currentTimeMillis();
        plugin.exp().touch(p, p.getLocation());
        plugin.packs().onJoin(p);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent e) {
        Player p = e.getPlayer();
        UUID id = p.getUniqueId();
        PlayerProfile profile = plugin.classManager().profile(id);
        if (profile != null) {
            plugin.classManager().save(profile);
            plugin.classManager().unregister(profile);
        }
        plugin.exp().forget(id);
        plugin.combat().clear(id);
        plugin.packs().onQuit(id);
    }
}
