package com.hadesdc.hadesGens.mobcoins.shop;

import org.bukkit.inventory.ItemStack;

public class ShopItem {

    private final String id;
    private final ItemStack displayItem;
    private final double cost;
    private final String action; // Changed from command to action
    private final int slot;

    public ShopItem(String id, ItemStack displayItem, double cost, String action, int slot) {
        this.id = id;
        this.displayItem = displayItem.clone(); // Defensive copy
        this.cost = cost;
        this.action = action;
        this.slot = slot;
    }

    public String getId() {
        return id;
    }

    public ItemStack getDisplayItem() {
        return displayItem.clone(); // Defensive copy
    }

    public double getCost() {
        return cost;
    }

    public String getAction() { // Added getter
        return action;
    }

    public int getSlot() {
        return slot;
    }
}
