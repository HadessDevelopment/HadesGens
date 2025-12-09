package com.hadesdc.hadesGens.minions;

import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

public class MinionType {

    private final String id;
    private final String displayName;
    private final long actionDelay;
    private final Material blockToPlace;
    private final ItemStack tool;
    private final ItemStack helmet;
    private final ItemStack chestplate;
    private final ItemStack leggings;
    private final ItemStack boots;
    private final Color leatherColor;
    private final int inventorySize; // New field for minion's inventory size

    public MinionType(String id, String displayName, long actionDelay, Material blockToPlace, ItemStack tool, ItemStack helmet, ItemStack chestplate, ItemStack leggings, ItemStack boots, Color leatherColor, int inventorySize) {
        this.id = id;
        this.displayName = displayName;
        this.actionDelay = actionDelay;
        this.blockToPlace = blockToPlace;
        this.tool = tool;
        this.helmet = helmet;
        this.chestplate = chestplate;
        this.leggings = leggings;
        this.boots = boots;
        this.leatherColor = leatherColor;
        this.inventorySize = inventorySize;
    }

    public String getId() { return id; }
    public String getDisplayName() { return displayName; }
    public long getActionDelay() { return actionDelay; }
    public Material getBlockToPlace() { return blockToPlace; }
    public ItemStack getTool() { return tool; }
    public ItemStack getHelmet() { return helmet; }
    public ItemStack getChestplate() { return chestplate; }
    public ItemStack getLeggings() { return leggings; }
    public ItemStack getBoots() { return boots; }
    public Color getLeatherColor() { return leatherColor; }
    public int getInventorySize() { return inventorySize; } // Getter for inventory size
}
