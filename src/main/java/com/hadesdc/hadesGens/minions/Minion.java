package com.hadesdc.hadesGens.minions;

import com.hadesdc.hadesGens.HadesGens;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.entity.ArmorStand;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

public class Minion {

    private final HadesGens plugin; // Added plugin field
    private final UUID owner;
    private final String typeId;
    private Location location;
    private Location linkedChest;
    private transient ArmorStand entity;
    private long lastActionTime;
    private Inventory minionInventory; // Changed to Inventory object

    public Minion(HadesGens plugin, UUID owner, String typeId, Location location) {
        this.plugin = plugin; // Initialize plugin
        this.owner = owner;
        this.typeId = typeId;
        this.location = location;
        this.lastActionTime = System.currentTimeMillis();
        int inventorySize = plugin.getGeneralSettings().getInt("minions.inventory-size", 9);
        if (inventorySize % 9 != 0 || inventorySize < 9) {
            plugin.getLogger().warning("Minion inventory size in config.yml must be a multiple of 9 and at least 9. Defaulting to 9.");
            inventorySize = 9;
        }
        this.minionInventory = Bukkit.createInventory(null, inventorySize, "Minion Inventory");
    }

    // Constructor for loading from persistence
    public Minion(HadesGens plugin, UUID owner, String typeId, Location location, Location linkedChest, long lastActionTime, ItemStack[] inventoryContents) {
        this.plugin = plugin;
        this.owner = owner;
        this.typeId = typeId;
        this.location = location;
        this.linkedChest = linkedChest;
        this.lastActionTime = lastActionTime;
        int inventorySize = plugin.getGeneralSettings().getInt("minions.inventory-size", 9);
        if (inventorySize % 9 != 0 || inventorySize < 9) {
            plugin.getLogger().warning("Minion inventory size in config.yml must be a multiple of 9 and at least 9. Defaulting to 9.");
            inventorySize = 9;
        }
        this.minionInventory = Bukkit.createInventory(null, inventorySize, "Minion Inventory");
        if (inventoryContents != null) {
            this.minionInventory.setContents(inventoryContents);
        }
    }

    public UUID getOwner() {
        return owner;
    }

    public String getTypeId() {
        return typeId;
    }

    public MinionType getType() {
        return plugin.getMinionManager().getMinionType(typeId); // Use plugin field
    }

    public Location getLocation() {
        return location;
    }

    public void setLocation(Location location) {
        this.location = location;
    }

    public Location getLinkedChest() {
        return linkedChest;
    }

    public void setLinkedChest(Location linkedChest) {
        this.linkedChest = linkedChest;
    }

    public ArmorStand getEntity() {
        return entity;
    }

    public void setEntity(ArmorStand entity) {
        this.entity = entity;
    }

    public long getLastActionTime() {
        return lastActionTime;
    }

    public void setLastActionTime(long lastActionTime) {
        this.lastActionTime = lastActionTime;
    }

    public ItemStack[] getInventoryContents() {
        return minionInventory.getContents();
    }

    public void setInventoryContents(ItemStack[] inventoryContents) {
        this.minionInventory.setContents(inventoryContents);
    }

    /**
     * Attempts to add an item to the minion's inventory.
     * @param item The item to add.
     * @return True if the item was fully added, false otherwise (e.g., inventory full).
     */
    public boolean addItem(ItemStack item) {
        if (item == null || item.getType() == Material.AIR) return true;

        HashMap<Integer, ItemStack> remaining = minionInventory.addItem(item);
        return remaining.isEmpty(); // True if all items were added
    }

    public Inventory getMinionInventory() {
        return minionInventory;
    }
}
