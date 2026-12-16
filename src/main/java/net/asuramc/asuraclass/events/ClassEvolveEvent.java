package net.asuramc.asuraclass.events;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/** Fired on the main thread. Other plugins / later AsuraClass phases can listen to it. */
public class ClassEvolveEvent extends PlayerEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final String classId;
    private final String evolutionId;
    private final int tier;

    public ClassEvolveEvent(Player player, String classId, String evolutionId, int tier) {
        super(player);
        this.classId = classId;
        this.evolutionId = evolutionId;
        this.tier = tier;
    }

    public String classId() {
        return classId;
    }

    public String evolutionId() {
        return evolutionId;
    }

    public int tier() {
        return tier;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
