package com.hadesdc.hadesGens.spawners;

import com.hadesdc.hadesGens.HadesGens;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class SpawnerShopGUI {

    private final HadesGens plugin;
    private final SpawnerManager spawnerManager;
    private FileConfiguration spawnerShopConfig;

    public SpawnerShopGUI(HadesGens plugin) {
        this.plugin = plugin;
        this.spawnerManager = plugin.getSpawnerManager();
        loadSpawnerShopConfig();
    }

    public void loadSpawnerShopConfig() {
        File configFile = new File(plugin.getDataFolder(), "spawners/shop.yml"); // Updated path
        if (!configFile.exists()) {
            plugin.saveResource("spawners/shop.yml", false);
        }
        spawnerShopConfig = YamlConfiguration.loadConfiguration(configFile);
    }

    public void openSpawnerShopGUI(Player player) {
        String guiTitle = ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("gui-titles.spawner-shop-gui", "&8Spawner Shop"));
        Inventory gui = Bukkit.createInventory(null, 54, guiTitle);

        ConfigurationSection spawnersSection = spawnerShopConfig.getConfigurationSection("spawners");
        if (spawnersSection == null) {
            player.sendMessage(ChatColor.RED + "Spawner shop is not configured.");
            return;
        }

        for (String key : spawnersSection.getKeys(false)) {
            try {
                EntityType type = EntityType.valueOf(spawnersSection.getString(key + ".type"));
                double cost = spawnersSection.getDouble(key + ".cost");
                int slot = spawnersSection.getInt(key + ".slot");

                ItemStack spawnerItem = createGuiItem("spawner-shop-gui-items.spawner-item");
                ItemMeta meta = spawnerItem.getItemMeta();
                if (meta != null) {
                    String displayName = ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("spawner-shop-gui-items.spawner-item.display-name", "&e%spawner_type% Spawner"));
                    meta.setDisplayName(displayName.replace("%spawner_type%", spawnerManager.capitalize(type.name())));

                    List<String> lore = plugin.getGeneralSettings().getStringList("spawner-shop-gui-items.spawner-item.lore").stream()
                            .map(line -> ChatColor.translateAlternateColorCodes('&', line)
                                    .replace("%cost%", String.valueOf(cost)))
                            .collect(Collectors.toList());
                    meta.setLore(lore);
                    spawnerItem.setItemMeta(meta);
                }

                gui.setItem(slot, spawnerItem);
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Invalid EntityType for spawner shop item '" + key + "': " + spawnersSection.getString(key + ".type"));
            } catch (Exception e) {
                plugin.getLogger().severe("Error loading spawner shop item '" + key + "': " + e.getMessage());
            }
        }

        player.openInventory(gui);
    }

    public FileConfiguration getSpawnerShopConfig() {
        return spawnerShopConfig;
    }

    private ItemStack createGuiItem(String path) {
        ConfigurationSection section = plugin.getGeneralSettings().getConfigurationSection(path);
        if (section == null) {
            plugin.getLogger().warning("Missing configuration section for SpawnerShopGUI item: " + path);
            return new ItemStack(Material.BARRIER); // Return a barrier as a fallback
        }

        Material material = Material.matchMaterial(section.getString("material", "STONE"));
        if (material == null) {
            plugin.getLogger().warning("Invalid material for SpawnerShopGUI item at " + path + ". Using STONE.");
            material = Material.STONE;
        }

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        String displayName = ChatColor.translateAlternateColorCodes('&', section.getString("display-name", "Missing Name"));
        meta.setDisplayName(displayName);

        List<String> lore = section.getStringList("lore").stream()
                .map(line -> ChatColor.translateAlternateColorCodes('&', line))
                .collect(Collectors.toList());
        meta.setLore(lore);

        item.setItemMeta(meta);
        return item;
    }
}
