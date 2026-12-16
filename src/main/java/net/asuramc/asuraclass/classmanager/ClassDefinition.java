package net.asuramc.asuraclass.classmanager;

import net.kyori.adventure.text.format.TextColor;

import java.util.List;

public record ClassDefinition(String id, String name, String role, String description, TextColor color,
                              TextColor accent, String mechanicName, String mechanicDescription,
                              List<SkillInfo> passives, List<SkillInfo> baseSkills, SkillInfo baseUltimate,
                              List<EvolutionDefinition> firstEvolutions,
                              List<EvolutionDefinition> finalEvolutions) {

    public String colorHex() {
        return color.asHexString();
    }

    /** Final evolutions belonging to the given first evolution. */
    public List<EvolutionDefinition> finalsOf(String firstId) {
        return finalEvolutions.stream().filter(e -> firstId.equals(e.parentId())).toList();
    }
}
