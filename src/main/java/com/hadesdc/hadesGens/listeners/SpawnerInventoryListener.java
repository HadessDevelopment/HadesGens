package com.hadesdc.hadesGens.listeners;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.spawners.SpawnerGUI;
import com.hadesdc.hadesGens.spawners.SpawnerManager;
import com.hadesdc.hadesGens.spawners.SpawnerUpgradeGUI;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public class SpawnerInventoryListener implements Listener {

    private final HadesGens plugin;
    private final SpawnerManager spawnerManager;
    private final NamespacedKey spawnerChangeAmountKey;
    private final SpawnerGUI spawnerGUI;
    private final SpawnerUpgradeGUI spawnerUpgradeGUI;

    public SpawnerInventoryListener(HadesGens plugin) {
        this.plugin = plugin;
        this.spawnerManager = plugin.getSpawnerManager();
        this.spawnerChangeAmountKey = new NamespacedKey(plugin, "spawner_change_amount");
        this.spawnerGUI = new SpawnerGUI(plugin);
        this.spawnerUpgradeGUI = new SpawnerUpgradeGUI(plugin);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        CreatureSpawner spawner = SpawnerGUI.getSpawnerFromGUI(event.getInventory());
        if (spawner == null) {
            return; // Not a spawner GUI
        }

        event.setCancelled(true); // Cancel all clicks in the spawner GUI

        Player player = (Player) event.getWhoClicked();
        ItemStack clickedItem = event.getCurrentItem();
        ItemStack cursorItem = event.getCursor();

        // Handle fuel slot click
        if (event.getSlot() == 4) {
            Material fuelMaterial = Material.valueOf(spawnerManager.getUpgradeConfig().getString("fuel.item", "COAL_BLOCK"));
            if (cursorItem != null && cursorItem.getType() == fuelMaterial) {
                int amount = cursorItem.getAmount();
                long durationPerItem = spawnerManager.getUpgradeConfig().getLong("fuel.duration-per-item-seconds", 3600);
                spawnerManager.addFuelTime(spawner, durationPerItem * amount);
                event.setCursor(null); // Clear item from cursor
                player.sendMessage(ChatColor.GREEN + "Added " + amount + " fuel. New duration: " + spawnerManager.getFuelTime(spawner) + "s");
                spawnerGUI.openSpawnerGUI(player, spawner); // Refresh GUI
            }
            return;
        }

        if (clickedItem == null) {
            return;
        }

        // Handle upgrade button click
        if (clickedItem.getType() == Material.NETHER_STAR) {
            spawnerUpgradeGUI.openUpgradeGUI(player, spawner);
            return;
        }

        ItemMeta meta = clickedItem.getItemMeta();
        if (meta == null) return;
        
        Integer changeAmount = meta.getPersistentDataContainer().get(spawnerChangeAmountKey, PersistentDataType.INTEGER);

        if (changeAmount != null) {
            int currentStack = spawnerManager.getStackSize(spawner);

            if (changeAmount > 0) { // Adding spawners
                if (spawnerManager.addSpawners(player, spawner, changeAmount)) {
                    player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("spawner-inventory-listener-messages.add-success", "&aAdded %amount% spawners. New stack: %new_stack%"))
                            .replace("%amount%", String.valueOf(changeAmount))
                            .replace("%new_stack%", String.valueOf(spawnerManager.getStackSize(spawner))));
                } else {
                    player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("spawner-inventory-listener-messages.add-not-enough-inventory", "&cYou don't have enough spawners of that type in your inventory!")));
                }
            } else { // Removing spawners
                int amountToRemove = Math.abs(changeAmount);
                if (currentStack >= amountToRemove) {
                    if (spawnerManager.removeSpawners(player, spawner, amountToRemove)) {
                        player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("spawner-inventory-listener-messages.remove-success", "&aRemoved %amount% spawners. New stack: %new_stack%"))
                                .replace("%amount%", String.valueOf(amountToRemove))
                                .replace("%new_stack%", String.valueOf(spawnerManager.getStackSize(spawner))));
                    } else {
                        player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("spawner-inventory-listener-messages.remove-not-enough-space", "&cNot enough space in your inventory!")));
                    }
                } else {
                    player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("spawner-inventory-listener-messages.remove-not-enough-stack", "&cNot enough spawners in the stack to remove that many!")));
                }
            }
            // Update the GUI to reflect changes
            spawnerGUI.openSpawnerGUI(player, spawner);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        SpawnerGUI.removeSpawnerGUI(event.getInventory()); // Clean up the map
    }
}
