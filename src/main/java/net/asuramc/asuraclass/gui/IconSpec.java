package net.asuramc.asuraclass.gui;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;

/** One configurable icon: the resource-pack item model (nullable) plus the vanilla fallback material. */
public record IconSpec(NamespacedKey model, Material fallback) {}
