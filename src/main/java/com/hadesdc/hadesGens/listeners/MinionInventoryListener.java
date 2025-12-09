package com.hadesdc.hadesGens.listeners;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.minions.Minion;
import com.hadesdc.hadesGens.minions.MinionGUI;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class MinionInventoryListener implements Listener {

    private final HadesGens plugin;
    private final List<Integer> minionInventorySlots;

    public MinionInventoryListener(HadesGens plugin) {
        this.plugin = plugin;
        this.minionInventorySlots = plugin.getGeneralSettings().getIntegerList("minions.minion-inventory-slots");
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        Minion minion = MinionGUI.getMinionFromInventory(event.getInventory());
        if (minion == null) {
            return; // Not a minion inventory GUI
        }

        // Prevent clicking outside the GUI or on nothing
        if (event.getCurrentItem() == null || event.getRawSlot() < 0) {
            return;
        }

        // Check if the clicked slot is a filler slot (i.e., not a minion inventory slot)
        if (!minionInventorySlots.contains(event.getRawSlot())) {
            event.setCancelled(true); // Cancel all actions on filler slots
            if (plugin.isDebugMode()) { // Changed to plugin.isDebugMode()
                plugin.getLogger().info(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-inventory-listener-messages.debug-click-cancelled", "DEBUG: Minion inventory click cancelled on filler slot %slot%"))
                        .replace("%slot%", String.valueOf(event.getRawSlot())));
            }
            return;
        }

        // Additional check for shift-clicking into filler slots from player inventory
        if (event.getClickedInventory() != null && event.getClickedInventory().equals(event.getWhoClicked().getInventory())) {
            if (event.isShiftClick()) {
                // If the item would go into a filler slot, it will be cancelled.
                // This is implicitly handled by the above check, but good to keep in mind.
            }
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        Minion minion = MinionGUI.getMinionFromInventory(event.getInventory());

        if (minion != null) {
            // Extract items from the designated GUI slots and put them into the minion's actual inventory
            Inventory minionInternalInventory = minion.getMinionInventory();
            minionInternalInventory.clear(); // Clear before setting to avoid duplicates/old items

            for (int i = 0; i < minionInternalInventory.getSize(); i++) {
                if (i < minionInventorySlots.size()) { // Ensure we don't go out of bounds of defined GUI slots
                    ItemStack itemInGUISlot = event.getInventory().getItem(minionInventorySlots.get(i));
                    if (itemInGUISlot != null) {
                        minionInternalInventory.setItem(i, itemInGUISlot);
                    }
                }
            }
            
            if (plugin.isDebugMode()) { // Changed to plugin.isDebugMode()
                plugin.getLogger().info(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-inventory-listener-messages.debug-saved-inventory", "DEBUG: Saved inventory for minion %type_id% on close. Contents: %contents%"))
                        .replace("%type_id%", minion.getTypeId())
                        .replace("%contents%", Arrays.toString(minion.getInventoryContents())));
            }
            MinionGUI.removeMinionInventory(event.getInventory()); // Clean up the map
        }
    }
}
