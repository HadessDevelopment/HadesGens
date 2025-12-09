package com.hadesdc.hadesGens.playershops;

import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public class PlayerShop {

    private final UUID owner;
    private final Location chestLocation;
    private ItemStack itemForSale;
    private double price;
    private int quantity;
    private String itemDisplayName;
    private UUID armorStandUUID;
    private double earnings; // New field for shop earnings

    public PlayerShop(UUID owner, Location chestLocation, ItemStack itemForSale, double price, int quantity, String itemDisplayName) {
        this.owner = owner;
        this.chestLocation = chestLocation;
        this.itemForSale = itemForSale.clone(); // Defensive copy
        this.price = price;
        this.quantity = quantity;
        this.itemDisplayName = itemDisplayName;
        this.earnings = 0.0; // Initialize earnings
    }

    public UUID getOwner() {
        return owner;
    }

    public Location getChestLocation() {
        return chestLocation;
    }

    public ItemStack getItemForSale() {
        return itemForSale.clone(); // Defensive copy
    }

    public void setItemForSale(ItemStack itemForSale) {
        this.itemForSale = itemForSale.clone(); // Defensive copy
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public String getItemDisplayName() {
        return itemDisplayName;
    }

    public void setItemDisplayName(String itemDisplayName) {
        this.itemDisplayName = itemDisplayName;
    }

    public UUID getArmorStandUUID() {
        return armorStandUUID;
    }

    public void setArmorStandUUID(UUID armorStandUUID) {
        this.armorStandUUID = armorStandUUID;
    }

    public double getEarnings() {
        return earnings;
    }

    public void setEarnings(double earnings) {
        this.earnings = earnings;
    }

    public void addEarnings(double amount) {
        this.earnings += amount;
    }
}
