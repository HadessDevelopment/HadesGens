package com.hadesdc.hadesGens.skyblock;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.spawners.SpawnerManager;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class IslandLevelManager {

    private final HadesGens plugin;
    private final Map<Material, Integer> blockValues = new HashMap<>();
    private final Map<EntityType, Integer> spawnerValues = new HashMap<>(); // New map for spawner values
    private final Map<UUID, Integer> islandLevels = new HashMap<>();

    public IslandLevelManager(HadesGens plugin) {
        this.plugin = plugin;
        loadBlockValues();
    }

    public void loadBlockValues() {
        File configFile = new File(plugin.getDataFolder(), "island_levels.yml");
        if (!configFile.exists()) {
            plugin.saveResource("island_levels.yml", false);
        }
        FileConfiguration config = YamlConfiguration.loadConfiguration(configFile);

        // Load block values
        ConfigurationSection blockValuesSection = config.getConfigurationSection("block-values");
        if (blockValuesSection != null) {
            for (String key : blockValuesSection.getKeys(false)) {
                try {
                    Material material = Material.valueOf(key);
                    int value = blockValuesSection.getInt(key);
                    blockValues.put(material, value);
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Invalid material in island_levels.yml: " + key);
                }
            }
        }

        // Load spawner values
        ConfigurationSection spawnerValuesSection = config.getConfigurationSection("spawner-values");
        if (spawnerValuesSection != null) {
            for (String key : spawnerValuesSection.getKeys(false)) {
                try {
                    EntityType entityType = EntityType.valueOf(key);
                    int value = spawnerValuesSection.getInt(key);
                    spawnerValues.put(entityType, value);
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Invalid EntityType in island_levels.yml: " + key);
                }
            }
        }
    }

    public int calculateIslandLevel(Location center, int radius) {
        int level = 0;
        SpawnerManager spawnerManager = plugin.getSpawnerManager();

        for (int x = -radius; x <= radius; x++) {
            for (int y = 0; y < center.getWorld().getMaxHeight(); y++) {
                for (int z = -radius; z <= radius; z++) {
                    Block block = center.clone().add(x, y, z).getBlock();
                    if (block.getType() == Material.AIR) continue;

                    if (block.getType() == Material.SPAWNER && block.getState() instanceof CreatureSpawner) {
                        CreatureSpawner spawner = (CreatureSpawner) block.getState();
                        EntityType spawnerType = spawnerManager.getSpawnerTypeFromBlock(spawner);
                        if (spawnerType == null) spawnerType = spawner.getSpawnedType();
                        if (spawnerType == null) spawnerType = spawnerManager.getDefaultSpawnerType();

                        int stackSize = spawnerManager.getStackSize(spawner);
                        int baseValue = spawnerValues.getOrDefault(spawnerType, spawnerValues.getOrDefault(EntityType.PIG, 100));
                        level += baseValue * stackSize;
                    } else {
                        level += blockValues.getOrDefault(block.getType(), blockValues.getOrDefault(Material.DIRT, 1));
                    }
                }
            }
        }
        return level;
    }

    public void setIslandLevel(UUID owner, int level) {
        islandLevels.put(owner, level);
    }

    public int getIslandLevel(UUID owner) {
        return islandLevels.getOrDefault(owner, 0);
    }

    public Map<UUID, Integer> getTopIslands(int count) {
        Map<UUID, Integer> sortedIslands = new HashMap<>();
        islandLevels.entrySet().stream()
                .sorted(Map.Entry.<UUID, Integer>comparingByValue().reversed())
                .limit(count)
                .forEach(entry -> sortedIslands.put(entry.getKey(), entry.getValue()));
        return sortedIslands;
    }
}
