package net.asuramc.asuraclass.evolution;

import net.asuramc.asuraclass.AsuraClassPlugin;
import net.asuramc.asuraclass.classmanager.ClassDefinition;
import net.asuramc.asuraclass.classmanager.ClassProgress;
import net.asuramc.asuraclass.classmanager.EvolutionDefinition;
import net.asuramc.asuraclass.classmanager.PlayerProfile;
import net.asuramc.asuraclass.events.ClassEvolveEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.time.Duration;

/** Permanent evolution choices. Every check and the state change happen in one synchronous call on the main thread,
 *  so double-clicks and parallel clicks can never apply a choice twice. */
public final class EvolutionService {
    public enum Result { OK, NO_CLASS, INVALID, ALREADY_CHOSEN, NOT_READY }

    private final AsuraClassPlugin plugin;

    public EvolutionService(AsuraClassPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean firstChoiceAvailable(ClassProgress c) {
        return c != null && c.firstEvolution == null && c.level >= plugin.settings().firstEvolutionLevel;
    }

    public boolean finalChoiceAvailable(ClassProgress c) {
        return c != null && c.firstEvolution != null && c.finalEvolution == null
                && c.level >= plugin.settings().finalEvolutionLevel;
    }

    public Result choose(Player player, String evolutionId) {
        PlayerProfile pr = plugin.classManager().profile(player);
        if (pr == null || pr.active() == null) return Result.NO_CLASS;
        ClassProgress c = pr.active();
        EvolutionDefinition e = plugin.registry().evolution(evolutionId);
        if (e == null || !e.classId().equals(c.classId)) return Result.INVALID;

        if (e.tier() == 1) {
            if (c.firstEvolution != null) return Result.ALREADY_CHOSEN;
            if (c.level < plugin.settings().firstEvolutionLevel) return Result.NOT_READY;
            c.firstEvolution = e.id();
        } else {
            if (c.firstEvolution == null || !e.parentId().equals(c.firstEvolution)) return Result.INVALID;
            if (c.finalEvolution != null) return Result.ALREADY_CHOSEN;
            if (c.level < plugin.settings().finalEvolutionLevel) return Result.NOT_READY;
            c.finalEvolution = e.id();
        }
        pr.titles.add(e.id());
        pr.dirty = true;
        plugin.classManager().save(pr);

        ClassDefinition def = plugin.registry().get(c.classId);
        Bukkit.getPluginManager().callEvent(new ClassEvolveEvent(player, c.classId, e.id(), e.tier()));
        present(player, def, e);
        return Result.OK;
    }

    private void present(Player player, ClassDefinition def, EvolutionDefinition e) {
        Component title = Component.text(e.name()).color(def.color());
        Component sub = plugin.messages().plain(e.tier() == 1 ? "evolution.chosen-first" : "evolution.chosen-final",
                Placeholder.unparsed("evolution", e.name()));
        player.showTitle(Title.title(title, sub,
                Title.Times.times(Duration.ofMillis(400), Duration.ofSeconds(e.tier() == 2 ? 5 : 3), Duration.ofSeconds(1))));
        player.sendMessage(plugin.messages().get(e.tier() == 1 ? "evolution.chosen-first" : "evolution.chosen-final",
                Placeholder.unparsed("evolution", e.name())));
        plugin.fx().levelUp(player, plugin.settings(), true);
    }
}
