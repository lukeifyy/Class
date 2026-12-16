package net.asuramc.asuraclass.events;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/** Fired on the main thread. Other plugins / later AsuraClass phases can listen to it. */
public class ClassLevelUpEvent extends PlayerEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final String classId;
    private final int oldLevel;
    private final int newLevel;

    public ClassLevelUpEvent(Player player, String classId, int oldLevel, int newLevel) {
        super(player);
        this.classId = classId;
        this.oldLevel = oldLevel;
        this.newLevel = newLevel;
    }

    public String classId() {
        return classId;
    }

    public int oldLevel() {
        return oldLevel;
    }

    public int newLevel() {
        return newLevel;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
