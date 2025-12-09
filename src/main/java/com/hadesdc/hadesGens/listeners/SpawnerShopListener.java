package com.hadesdc.hadesGens.listeners;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.mobcoins.MobcoinManager;
import com.hadesdc.hadesGens.spawners.SpawnerShopGUI;
import com.hadesdc.hadesGens.spawners.SpawnerManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class SpawnerShopListener implements Listener {

    private final HadesGens plugin;
    private final MobcoinManager mobcoinManager;
    private final SpawnerManager spawnerManager;
    private final SpawnerShopGUI spawnerShopGUI;

    public SpawnerShopListener(HadesGens plugin) {
        this.plugin = plugin;
        this.mobcoinManager = plugin.getMobcoinManager();
        this.spawnerManager = plugin.getSpawnerManager();
        this.spawnerShopGUI = new SpawnerShopGUI(plugin);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        String guiTitle = ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("gui-titles.spawner-shop-gui", "&8Spawner Shop"));

        if (!event.getView().getTitle().equals(guiTitle)) {
            return;
        }

        event.setCancelled(true);

        ItemStack clickedItem = event.getCurrentItem();
        if (clickedItem == null || !clickedItem.hasItemMeta()) {
            return;
        }

        Player player = (Player) event.getWhoClicked();
        FileConfiguration config = spawnerShopGUI.getSpawnerShopConfig(); // Access config from GUI class
        ConfigurationSection spawnersSection = config.getConfigurationSection("spawners");

        if (spawnersSection == null) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("spawner-shop-listener-messages.shop-not-configured", "&cSpawner shop is not configured.")));
            return;
        }

        for (String key : spawnersSection.getKeys(false)) {
            int slot = spawnersSection.getInt(key + ".slot");
            if (event.getSlot() == slot) {
                EntityType type = EntityType.valueOf(spawnersSection.getString(key + ".type"));
                double cost = spawnersSection.getDouble(key + ".cost");

                if (mobcoinManager.takeMobcoins(player.getUniqueId(), cost)) {
                    player.getInventory().addItem(spawnerManager.createSpawnerItemStack(type, 1));
                    player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("spawner-shop-listener-messages.purchase-success", "&aYou purchased a %spawner_type% spawner!"))
                            .replace("%spawner_type%", type.name().toLowerCase()));
                    player.closeInventory();
                } else {
                    player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("spawner-shop-listener-messages.not-enough-mobcoins", "&cYou don't have enough mobcoins for that!")));
                }
                return;
            }
        }
    }
}
