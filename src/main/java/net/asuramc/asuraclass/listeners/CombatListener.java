package net.asuramc.asuraclass.listeners;

import net.asuramc.asuraclass.AsuraClassPlugin;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

/** Tags players as "in combat" for class-switch restrictions. */
public final class CombatListener implements Listener {
    private final AsuraClassPlugin plugin;

    public CombatListener(AsuraClassPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof LivingEntity victim)) return;
        Object src = e.getDamager();
        if (src instanceof Projectile pr && pr.getShooter() instanceof Player shooter) src = shooter;
        if (victim instanceof Player vp) plugin.combat().tag(vp.getUniqueId());
        if (src instanceof Player dp) plugin.combat().tag(dp.getUniqueId());
    }
}
