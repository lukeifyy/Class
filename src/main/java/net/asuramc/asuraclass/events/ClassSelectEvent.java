package net.asuramc.asuraclass.events;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;

/** Fired on the main thread. Other plugins / later AsuraClass phases can listen to it. */
public class ClassSelectEvent extends PlayerEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private final String previousClassId;
    private final String classId;

    public ClassSelectEvent(Player player, String previousClassId, String classId) {
        super(player);
        this.previousClassId = previousClassId;
        this.classId = classId;
    }

    public String previousClassId() {
        return previousClassId;
    }

    public String classId() {
        return classId;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
