package com.hadesdc.hadesGens.listeners;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.mobcoins.MobcoinManager;
import com.hadesdc.hadesGens.spawners.SpawnerGUI;
import com.hadesdc.hadesGens.spawners.SpawnerManager;
import com.hadesdc.hadesGens.spawners.SpawnerUpgradeGUI;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;

public class SpawnerUpgradeListener implements Listener {

    private final HadesGens plugin;
    private final SpawnerManager spawnerManager;
    private final MobcoinManager mobcoinManager;
    private final SpawnerGUI spawnerGUI;

    public SpawnerUpgradeListener(HadesGens plugin) {
        this.plugin = plugin;
        this.spawnerManager = plugin.getSpawnerManager();
        this.mobcoinManager = plugin.getMobcoinManager();
        this.spawnerGUI = new SpawnerGUI(plugin);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        String guiTitle = ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("gui-titles.spawner-upgrade-gui", "Spawner Upgrades"));
        if (!event.getView().getTitle().equals(guiTitle)) {
            return;
        }

        event.setCancelled(true);
        Player player = (Player) event.getWhoClicked();
        ItemStack clickedItem = event.getCurrentItem();

        if (clickedItem == null || clickedItem.getType() == Material.AIR) {
            return;
        }

        CreatureSpawner spawner = SpawnerUpgradeGUI.getSpawnerFromUpgradeGUI(event.getInventory());
        if (spawner == null) {
            player.closeInventory();
            return;
        }

        // Handle Back Button
        if (clickedItem.getType() == Material.ARROW) {
            spawnerGUI.openSpawnerGUI(player, spawner);
            return;
        }

        String upgradeType = null;
        if (clickedItem.getType() == Material.SUGAR) {
            upgradeType = "SPEED";
        } else if (clickedItem.getType() == Material.EMERALD) {
            upgradeType = "EFFICIENCY";
        } else if (clickedItem.getType() == Material.DRAGON_EGG) {
            upgradeType = "EMPOWERED";
        } else if (clickedItem.getType() == Material.GLOWSTONE) {
            upgradeType = "DAYLIGHT_HUNTER";
        } else if (clickedItem.getType() == Material.BEACON) {
            upgradeType = "CHUNK_LOADER";
        }

        if (upgradeType != null) {
            int currentLevel = spawnerManager.getUpgradeLevel(spawner, upgradeType);
            int maxLevel = spawnerManager.getUpgradeConfig().getInt("upgrades." + upgradeType + ".max-level", 1);

            if (currentLevel >= maxLevel) {
                player.sendMessage(ChatColor.RED + "This upgrade is already at the maximum level.");
                return;
            }

            double cost = spawnerManager.getUpgradeCost(upgradeType, currentLevel + 1);
            if (cost == -1) {
                player.sendMessage(ChatColor.RED + "This upgrade cannot be purchased.");
                return;
            }

            if (mobcoinManager.takeMobcoins(player.getUniqueId(), cost)) {
                spawnerManager.setUpgradeLevel(spawner, upgradeType, currentLevel + 1);
                player.sendMessage(ChatColor.GREEN + "Successfully purchased " + upgradeType + " upgrade!");
                // Refresh the GUI
                new SpawnerUpgradeGUI(plugin).openUpgradeGUI(player, spawner);
            } else {
                player.sendMessage(ChatColor.RED + "You do not have enough Mobcoins to purchase this upgrade.");
            }
        }
    }
    
    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        SpawnerUpgradeGUI.removeUpgradeGUI(event.getInventory());
    }
}
