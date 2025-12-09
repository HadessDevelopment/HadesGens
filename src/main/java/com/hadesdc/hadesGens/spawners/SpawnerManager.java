package com.hadesdc.hadesGens.spawners;

import com.hadesdc.hadesGens.HadesGens;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class SpawnerManager {

    private final HadesGens plugin;
    private final NamespacedKey spawnerStackKey;
    private final NamespacedKey spawnerTypeKey;
    public final NamespacedKey spawnerDisplayTag;
    private final NamespacedKey speedUpgradeKey;
    private final NamespacedKey efficiencyUpgradeKey;
    private final NamespacedKey chunkLoaderUpgradeKey;
    private final NamespacedKey empoweredUpgradeKey;
    private final NamespacedKey daylightHunterUpgradeKey;
    private final NamespacedKey fuelTimeKey;
    
    private int maxStackSize;
    private double mergeRadius;
    private EntityType defaultSpawnerType;
    private boolean enableNametags;

    private final Map<Location, UUID> spawnerDisplayStands = new HashMap<>();
    private final Set<UUID> activeSpawnerMobs = Collections.synchronizedSet(new HashSet<>());
    private FileConfiguration upgradeConfig;

    public SpawnerManager(HadesGens plugin) {
        this.plugin = plugin;
        this.spawnerStackKey = new NamespacedKey(plugin, "spawner_stack_size");
        this.spawnerTypeKey = new NamespacedKey(plugin, "spawner_entity_type");
        this.spawnerDisplayTag = new NamespacedKey(plugin, "spawner_display_tag");
        this.speedUpgradeKey = new NamespacedKey(plugin, "spawner_upgrade_speed");
        this.efficiencyUpgradeKey = new NamespacedKey(plugin, "spawner_upgrade_efficiency");
        this.chunkLoaderUpgradeKey = new NamespacedKey(plugin, "spawner_upgrade_chunkloader");
        this.empoweredUpgradeKey = new NamespacedKey(plugin, "spawner_upgrade_empowered");
        this.daylightHunterUpgradeKey = new NamespacedKey(plugin, "spawner_upgrade_daylight");
        this.fuelTimeKey = new NamespacedKey(plugin, "spawner_fuel_time");
        loadConfig();
        loadUpgradeConfig();
    }

    public void loadConfig() {
        File configFile = new File(plugin.getDataFolder(), "spawners/config.yml");
        if (!configFile.exists()) {
            plugin.saveResource("spawners/config.yml", false);
        }
        FileConfiguration config = YamlConfiguration.loadConfiguration(configFile);

        this.maxStackSize = config.getInt("max-stack-size", 1024);
        this.mergeRadius = config.getDouble("merge-radius", 5.0);
        try {
            this.defaultSpawnerType = EntityType.valueOf(config.getString("default-spawner-type", "PIG"));
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Invalid default-spawner-type in spawners/config.yml. Defaulting to PIG.");
            this.defaultSpawnerType = EntityType.PIG;
        }
        this.enableNametags = config.getBoolean("enable-nametags", true);
    }

    public void loadUpgradeConfig() {
        File upgradeConfigFile = new File(plugin.getDataFolder(), "spawners/upgrades.yml"); // Updated path
        if (!upgradeConfigFile.exists()) {
            plugin.saveResource("spawners/upgrades.yml", false);
        }
        upgradeConfig = YamlConfiguration.loadConfiguration(upgradeConfigFile);
    }

    public int getUpgradeLevel(CreatureSpawner spawner, String upgradeType) {
        NamespacedKey key;
        switch (upgradeType.toUpperCase()) {
            case "SPEED":
                key = speedUpgradeKey;
                break;
            case "EFFICIENCY":
                key = efficiencyUpgradeKey;
                break;
            case "CHUNK_LOADER":
                key = chunkLoaderUpgradeKey;
                break;
            case "EMPOWERED":
                key = empoweredUpgradeKey;
                break;
            case "DAYLIGHT_HUNTER":
                key = daylightHunterUpgradeKey;
                break;
            default:
                return 0;
        }
        return spawner.getPersistentDataContainer().getOrDefault(key, PersistentDataType.INTEGER, 0);
    }

    public void setUpgradeLevel(CreatureSpawner spawner, String upgradeType, int level) {
        NamespacedKey key;
        switch (upgradeType.toUpperCase()) {
            case "SPEED":
                key = speedUpgradeKey;
                break;
            case "EFFICIENCY":
                key = efficiencyUpgradeKey;
                break;
            case "CHUNK_LOADER":
                key = chunkLoaderUpgradeKey;
                if (level > 0) {
                    spawner.getChunk().setForceLoaded(true);
                } else {
                    spawner.getChunk().setForceLoaded(false);
                }
                break;
            case "EMPOWERED":
                key = empoweredUpgradeKey;
                break;
            case "DAYLIGHT_HUNTER":
                key = daylightHunterUpgradeKey;
                break;
            default:
                return;
        }
        spawner.getPersistentDataContainer().set(key, PersistentDataType.INTEGER, level);
        spawner.update();
    }

    public double getUpgradeCost(String upgradeType, int level) {
        return upgradeConfig.getDouble("upgrades." + upgradeType.toUpperCase() + ".levels." + level + ".cost", -1);
    }

    public double getUpgradeValue(String upgradeType, int level) {
        return upgradeConfig.getDouble("upgrades." + upgradeType.toUpperCase() + ".levels." + level + ".value", 0.0);
    }
    
    public FileConfiguration getUpgradeConfig() {
        return upgradeConfig;
    }

    public long getFuelTime(CreatureSpawner spawner) {
        return spawner.getPersistentDataContainer().getOrDefault(fuelTimeKey, PersistentDataType.LONG, 0L);
    }

    public void addFuelTime(CreatureSpawner spawner, long seconds) {
        long currentFuel = getFuelTime(spawner);
        spawner.getPersistentDataContainer().set(fuelTimeKey, PersistentDataType.LONG, currentFuel + seconds);
        spawner.update();
    }

    public void consumeFuelTime(CreatureSpawner spawner, long seconds) {
        long currentFuel = getFuelTime(spawner);
        spawner.getPersistentDataContainer().set(fuelTimeKey, PersistentDataType.LONG, Math.max(0, currentFuel - seconds));
        spawner.update();
    }

    public int getStackSize(CreatureSpawner spawner) {
        return spawner.getPersistentDataContainer().getOrDefault(spawnerStackKey, PersistentDataType.INTEGER, 1);
    }

    public void setStackSize(CreatureSpawner spawner, int size) {
        size = Math.min(size, maxStackSize);
        spawner.getPersistentDataContainer().set(spawnerStackKey, PersistentDataType.INTEGER, size);
        if (size <= 0) {
            removeStackDisplayArmorStand(spawner);
            spawner.getBlock().setType(Material.AIR);
        } else {
            if (enableNametags) {
                updateStackDisplayArmorStand(spawner);
            } else {
                removeStackDisplayArmorStand(spawner);
            }
        }
        spawner.update();
    }

    public void incrementStackSize(CreatureSpawner spawner, int amount) {
        int currentSize = getStackSize(spawner);
        setStackSize(spawner, currentSize + amount);
    }

    public ItemStack createSpawnerItemStack(EntityType type, int amount) {
        ItemStack item = new ItemStack(Material.SPAWNER, amount);
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            String entityName = type.name().replace("_", " ").toLowerCase();
            meta.setDisplayName(ChatColor.YELLOW + capitalize(entityName) + " Spawner");

            meta.getPersistentDataContainer().set(spawnerTypeKey, PersistentDataType.STRING, type.name());
            item.setItemMeta(meta);
        }
        return item;
    }

    public EntityType getSpawnerTypeFromItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        String typeName = item.getItemMeta().getPersistentDataContainer().get(spawnerTypeKey, PersistentDataType.STRING);
        if (typeName == null) return null;
        try {
            return EntityType.valueOf(typeName);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public EntityType getSpawnerTypeFromBlock(CreatureSpawner spawner) {
        String typeName = spawner.getPersistentDataContainer().get(spawnerTypeKey, PersistentDataType.STRING);
        if (typeName == null) return null;
        try {
            return EntityType.valueOf(typeName);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public void spawnStackDisplayArmorStand(CreatureSpawner spawner) {
        if (!enableNametags) return;

        removeStackDisplayArmorStand(spawner);

        Location loc = spawner.getLocation().clone().add(0.5, -0.5, 0.5);
        ArmorStand as = (ArmorStand) loc.getWorld().spawnEntity(loc, EntityType.ARMOR_STAND);

        as.setGravity(false);
        as.setSmall(true);
        as.setVisible(false);
        as.setCustomNameVisible(true);
        as.setMarker(true);
        as.getPersistentDataContainer().set(spawnerDisplayTag, PersistentDataType.STRING, "true");

        spawnerDisplayStands.put(spawner.getLocation(), as.getUniqueId());
        updateStackDisplayArmorStand(spawner);
    }

    public void updateStackDisplayArmorStand(CreatureSpawner spawner) {
        if (!enableNametags) {
            removeStackDisplayArmorStand(spawner);
            return;
        }

        UUID asUUID = spawnerDisplayStands.get(spawner.getLocation());
        if (asUUID == null) {
            spawnStackDisplayArmorStand(spawner);
            return;
        }

        Entity entity = Bukkit.getEntity(asUUID);
        if (entity instanceof ArmorStand) {
            ArmorStand as = (ArmorStand) entity;
            EntityType spawnerType = getSpawnerTypeFromBlock(spawner);
            if (spawnerType == null) spawnerType = spawner.getSpawnedType();
            if (spawnerType == null) spawnerType = defaultSpawnerType;

            String entityName = spawnerType.name().replace("_", " ").toLowerCase();
            int stackSize = getStackSize(spawner);
            as.setCustomName(ChatColor.YELLOW + capitalize(entityName) + " Spawner " + ChatColor.GRAY + "[" + ChatColor.AQUA + stackSize + ChatColor.GRAY + "]");
        } else {
            spawnerDisplayStands.remove(spawner.getLocation());
            spawnStackDisplayArmorStand(spawner);
        }
    }

    public void removeStackDisplayArmorStand(CreatureSpawner spawner) {
        UUID asUUID = spawnerDisplayStands.remove(spawner.getLocation());
        if (asUUID != null) {
            Entity entity = Bukkit.getEntity(asUUID);
            if (entity instanceof ArmorStand && entity.getPersistentDataContainer().has(spawnerDisplayTag, PersistentDataType.STRING)) {
                entity.remove();
            }
        }
    }

    public String capitalize(String str) { // Made public
        if (str == null || str.isEmpty()) {
            return str;
        }
        return str.substring(0, 1).toUpperCase() + str.substring(1);
    }

    public NamespacedKey getSpawnerStackKey() {
        return spawnerStackKey;
    }

    public NamespacedKey getSpawnerTypeKey() {
        return spawnerTypeKey;
    }

    public NamespacedKey getSpawnerDisplayTag() {
        return spawnerDisplayTag;
    }

    public EntityType getDefaultSpawnerType() {
        return defaultSpawnerType;
    }

    public double getMergeRadius() {
        return mergeRadius;
    }

    public int getMaxStackSize() {
        return maxStackSize;
    }

    // New methods for tracking active spawner mobs
    public void addActiveSpawnerMob(UUID mobUUID) {
        activeSpawnerMobs.add(mobUUID);
    }

    public void removeActiveSpawnerMob(UUID mobUUID) {
        activeSpawnerMobs.remove(mobUUID);
    }

    public Set<UUID> getActiveSpawnerMobs() {
        return Collections.unmodifiableSet(activeSpawnerMobs);
    }

    public boolean addSpawners(Player player, CreatureSpawner spawner, int amount) {
        EntityType spawnerType = getSpawnerTypeFromBlock(spawner);
        if (spawnerType == null) return false;

        int currentStack = getStackSize(spawner);
        if (currentStack + amount > maxStackSize) {
            amount = maxStackSize - currentStack;
            if (amount <= 0) return false;
        }

        ItemStack spawnerItem = createSpawnerItemStack(spawnerType, 1);

        int removedCount = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.isSimilar(spawnerItem)) {
                int toRemove = Math.min(item.getAmount(), amount - removedCount);
                item.setAmount(item.getAmount() - toRemove);
                removedCount += toRemove;
                if (removedCount == amount) break;
            }
        }

        if (removedCount > 0) {
            setStackSize(spawner, currentStack + removedCount);
            player.updateInventory();
            return true;
        }
        return false;
    }

    public boolean removeSpawners(Player player, CreatureSpawner spawner, int amount) {
        int currentStack = getStackSize(spawner);
        if (currentStack < amount) return false;

        EntityType spawnerType = getSpawnerTypeFromBlock(spawner);
        if (spawnerType == null) return false;

        ItemStack spawnerItem = createSpawnerItemStack(spawnerType, amount);
        
        if (player.getInventory().firstEmpty() == -1 && !player.getInventory().contains(spawnerItem.getType())) {
            return false;
        }

        setStackSize(spawner, currentStack - amount);
        player.getInventory().addItem(spawnerItem);
        player.updateInventory();
        return true;
    }
}
