package com.hadesdc.hadesGens.island.upgrades;

import org.bukkit.ChatColor;
import org.bukkit.Material;

public enum IslandUpgradeType {
    SPAWNER_BOOSTER("Spawner Booster", Material.NETHERITE_BLOCK, ChatColor.AQUA),
    CROP_GROWTH_ACCELERATOR("Crop Growth Accelerator", Material.EMERALD_BLOCK, ChatColor.GREEN),
    MOB_DROP_MULTIPLIER("Mob Drop Multiplier", Material.DIAMOND_BLOCK, ChatColor.LIGHT_PURPLE);

    private final String displayName;
    private final Material material;
    private final ChatColor color;

    IslandUpgradeType(String displayName, Material material, ChatColor color) {
        this.displayName = displayName;
        this.material = material;
        this.color = color;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Material getMaterial() {
        return material;
    }

    public ChatColor getColor() {
        return color;
    }
}
