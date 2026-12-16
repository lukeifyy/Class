package net.asuramc.asuraclass.classmanager;

import java.util.List;

/**
 * tier 1 = first evolution (level 50), tier 2 = final evolution (level 100).
 * parentId is the first evolution for tier 2, or null for tier 1.
 */
public record EvolutionDefinition(String id, String name, int tier, String classId, String parentId,
                                  String description, String ultimate, List<SkillInfo> skills) {}
