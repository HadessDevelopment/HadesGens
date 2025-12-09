package com.hadesdc.hadesGens.island.upgrades;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.skyblock.Island;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

public class IslandUpgradeManager {

    private final HadesGens plugin;
    private final Map<Location, IslandUpgrade> placedUpgrades = new HashMap<>();
    private final NamespacedKey upgradeTypeKey;
    private final NamespacedKey upgradeLevelKey;

    private File upgradesFile;
    private FileConfiguration upgradesConfig;

    public IslandUpgradeManager(HadesGens plugin) {
        this.plugin = plugin;
        this.upgradeTypeKey = new NamespacedKey(plugin, "island_upgrade_type");
        this.upgradeLevelKey = new NamespacedKey(plugin, "island_upgrade_level");
        setupUpgradeFile();
    }

    private void setupUpgradeFile() {
        upgradesFile = new File(plugin.getDataFolder(), "island_upgrades.yml");
        if (!upgradesFile.exists()) {
            try {
                upgradesFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not create island_upgrades.yml", e);
            }
        }
        upgradesConfig = YamlConfiguration.loadConfiguration(upgradesFile);
    }

    public void saveUpgrades() {
        upgradesConfig.set("upgrades", null); // Clear previous data
        ConfigurationSection upgradesSection = upgradesConfig.createSection("upgrades");
        int i = 0;
        for (Map.Entry<Location, IslandUpgrade> entry : placedUpgrades.entrySet()) {
            IslandUpgrade upgrade = entry.getValue();
            String key = "upgrade_" + i++;
            upgradesSection.set(key + ".type", upgrade.getType().name());
            upgradesSection.set(key + ".location", upgrade.getLocation());
            upgradesSection.set(key + ".level", upgrade.getLevel());
            if (upgrade.getNametagUUID() != null) {
                upgradesSection.set(key + ".nametagUUID", upgrade.getNametagUUID().toString());
            }
        }
        try {
            upgradesConfig.save(upgradesFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save island_upgrades.yml", e);
        }
    }

    public void loadUpgrades() {
        placedUpgrades.clear();
        upgradesConfig = YamlConfiguration.loadConfiguration(upgradesFile); // Reload config in case it changed

        ConfigurationSection upgradesSection = upgradesConfig.getConfigurationSection("upgrades");
        if (upgradesSection != null) {
            for (String key : upgradesSection.getKeys(false)) {
                try {
                    IslandUpgradeType type = IslandUpgradeType.valueOf(upgradesSection.getString(key + ".type"));
                    Location location = upgradesSection.getLocation(key + ".location");
                    int level = upgradesSection.getInt(key + ".level");
                    UUID nametagUUID = null;
                    String uuidString = upgradesSection.getString(key + ".nametagUUID");
                    if (uuidString != null) {
                        nametagUUID = UUID.fromString(uuidString);
                    }

                    if (location != null) {
                        IslandUpgrade upgrade = new IslandUpgrade(type, location, level, nametagUUID);
                        placedUpgrades.put(location, upgrade);
                        // Re-spawn nametag on the main thread
                        new BukkitRunnable() {
                            @Override
                            public void run() {
                                spawnNametag(upgrade);
                            }
                        }.runTask(plugin);
                    } else {
                        plugin.getLogger().warning("Skipping island upgrade '" + key + "' due to missing location.");
                    }
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().log(Level.SEVERE, "Failed to load island upgrade '" + key + "' due to invalid type or UUID format: " + e.getMessage(), e);
                } catch (Exception e) {
                    plugin.getLogger().log(Level.SEVERE, "An unexpected error occurred while loading island upgrade '" + key + "': " + e.getMessage(), e);
                }
            }
        }
    }

    public void addUpgrade(IslandUpgrade upgrade) {
        placedUpgrades.put(upgrade.getLocation(), upgrade);
        spawnNametag(upgrade);
    }

    public void removeUpgrade(Location location) {
        IslandUpgrade upgrade = placedUpgrades.remove(location);
        if (upgrade != null && upgrade.getNametag() != null) {
            upgrade.getNametag().remove();
        }
    }

    public IslandUpgrade getUpgrade(Location location) {
        return placedUpgrades.get(location);
    }

    public int getTotalUpgradeLevel(Island island, IslandUpgradeType type) {
        int totalLevel = 0;
        for (IslandUpgrade upgrade : placedUpgrades.values()) {
            // Check if the upgrade is on the given island
            if (upgrade.getType() == type && plugin.getIslandManager().getIslandAt(upgrade.getLocation()) == island) {
                totalLevel += upgrade.getLevel();
            }
        }
        return totalLevel;
    }

    public void spawnNametag(IslandUpgrade upgrade) {
        // Remove existing nametag if it exists
        if (upgrade.getNametag() != null) {
            upgrade.getNametag().remove();
        }
        if (upgrade.getNametagUUID() != null) {
            Entity existingEntity = Bukkit.getEntity(upgrade.getNametagUUID());
            if (existingEntity instanceof ArmorStand) {
                existingEntity.remove();
            }
        }

        Location nametagLoc = upgrade.getLocation().clone().add(0.5, -0.5, 0.5);
        ArmorStand as = (ArmorStand) nametagLoc.getWorld().spawnEntity(nametagLoc, EntityType.ARMOR_STAND);
        as.setGravity(false);
        as.setSmall(true);
        as.setVisible(false);
        as.setCustomNameVisible(true);
        as.setMarker(true);
        as.setCustomName(upgrade.getType().getColor() + upgrade.getType().getDisplayName() + " " + ChatColor.GRAY + "(Level " + upgrade.getLevel() + ")");
        upgrade.setNametag(as);
        upgrade.setNametagUUID(as.getUniqueId()); // Store the UUID
    }

    public ItemStack createUpgradeItem(IslandUpgradeType type, int level) {
        ItemStack item = new ItemStack(type.getMaterial());
        ItemMeta meta = item.getItemMeta();
        if (meta != null) { // Null check for ItemMeta
            meta.setDisplayName(type.getColor() + type.getDisplayName() + " " + ChatColor.GRAY + "(Level " + level + ")");
            meta.setLore(Arrays.asList(
                    ChatColor.GRAY + "Place this on your island to activate its effect."
            ));
            meta.getPersistentDataContainer().set(upgradeTypeKey, PersistentDataType.STRING, type.name());
            meta.getPersistentDataContainer().set(upgradeLevelKey, PersistentDataType.INTEGER, level);
            item.setItemMeta(meta);
        }
        return item;
    }

    public IslandUpgradeType getUpgradeTypeFromItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        String typeName = item.getItemMeta().getPersistentDataContainer().get(upgradeTypeKey, PersistentDataType.STRING);
        if (typeName == null) return null;
        try {
            return IslandUpgradeType.valueOf(typeName);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public int getUpgradeLevelFromItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return 1;
        return item.getItemMeta().getPersistentDataContainer().getOrDefault(upgradeLevelKey, PersistentDataType.INTEGER, 1);
    }
}
