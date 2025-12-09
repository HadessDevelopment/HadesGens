package com.hadesdc.hadesGens.minions;

import com.hadesdc.hadesGens.HadesGens;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.logging.Level;

public class MinionManager {

    private final HadesGens plugin;
    private final Map<String, MinionType> minionTypes = new HashMap<>();
    private final Map<UUID, List<Minion>> playerMinions = new HashMap<>();
    private final NamespacedKey minionTypeIdKey;
    private boolean minionsEnabled;
    private boolean debugMode;

    private File minionsDataFile;
    private FileConfiguration minionsDataConfig;

    public MinionManager(HadesGens plugin) {
        this.plugin = plugin;
        this.minionTypeIdKey = new NamespacedKey(plugin, "minion_type_id");
        setupMinionsDataFile();
        loadMinionTypes();
        loadMinions(); // Load minions after types are loaded
    }

    private void setupMinionsDataFile() {
        minionsDataFile = new File(plugin.getDataFolder(), "minions.yml");
        if (!minionsDataFile.exists()) {
            try {
                minionsDataFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not create minions.yml", e);
            }
        }
        minionsDataConfig = YamlConfiguration.loadConfiguration(minionsDataFile);
    }

    public void loadMinionTypes() {
        minionTypes.clear();
        File minionsFolder = new File(plugin.getDataFolder(), "minions");
        if (!minionsFolder.exists()) {
            minionsFolder.mkdirs();
        }

        File configFile = new File(minionsFolder, "config.yml");
        if (!configFile.exists()) {
            plugin.saveResource("minions/config.yml", false);
        }
        FileConfiguration mainConfig = YamlConfiguration.loadConfiguration(configFile);
        this.minionsEnabled = mainConfig.getBoolean("minions-enabled", true);
        this.debugMode = mainConfig.getBoolean("debug-mode", false);

        if (!minionsEnabled) {
            plugin.getLogger().warning("Minion system is disabled in minions/config.yml");
            return;
        }

        saveDefaultMinions();
        loadMinionsFromFolder(minionsFolder);
    }

    private void saveDefaultMinions() {
        plugin.saveResource("minions/miners/stone.yml", false);
        plugin.saveResource("minions/miners/coal.yml", false);
        plugin.saveResource("minions/miners/iron.yml", false);
        plugin.saveResource("minions/miners/gold.yml", false);
        plugin.saveResource("minions/miners/diamond.yml", false);
        plugin.saveResource("minions/miners/emerald.yml", false);
        plugin.saveResource("minions/lumberjacks/oak.yml", false);
        plugin.saveResource("minions/farmers/wheat.yml", false);
        plugin.saveResource("minions/farmers/carrot.yml", false);
        plugin.saveResource("minions/farmers/potato.yml", false);
    }

    private void loadMinionsFromFolder(File folder) {
        File[] files = folder.listFiles();
        if (files == null) return;

        for (File file : files) {
            if (file.isDirectory()) {
                loadMinionsFromFolder(file);
            } else if (file.getName().endsWith(".yml") && !file.getName().equals("config.yml")) {
                FileConfiguration config = YamlConfiguration.loadConfiguration(file);
                String id = config.getString("id");
                if (id == null) {
                    plugin.getLogger().warning("Minion config file " + file.getName() + " is missing 'id' field. Skipping.");
                    continue;
                }

                String displayName = ChatColor.translateAlternateColorCodes('&', config.getString("minion.display-name", id));
                long actionDelay = config.getLong("minion.action-delay", 5) * 20;
                
                Material blockToPlace = null;
                try {
                    blockToPlace = Material.valueOf(config.getString("minion.block-to-place"));
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Minion " + id + " has invalid 'block-to-place' material: " + config.getString("minion.block-to-place"));
                    continue;
                }

                ItemStack tool = null;
                try {
                    tool = new ItemStack(Material.valueOf(config.getString("minion.tool")));
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Minion " + id + " has invalid 'tool' material: " + config.getString("minion.tool"));
                    tool = new ItemStack(Material.WOODEN_PICKAXE); // Fallback
                }

                Color leatherColor = null;
                if (config.contains("minion.armor.leather-color")) {
                    try {
                        String[] rgb = config.getString("minion.armor.leather-color").split(",");
                        leatherColor = Color.fromRGB(Integer.parseInt(rgb[0]), Integer.parseInt(rgb[1]), Integer.parseInt(rgb[2]));
                    } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
                        plugin.getLogger().warning("Minion " + id + " has invalid 'leather-color' format: " + config.getString("minion.armor.leather-color"));
                    }
                }
                
                ItemStack helmet = createArmorItem(Material.valueOf(config.getString("minion.armor.helmet", "LEATHER_HELMET")), leatherColor);
                ItemStack chestplate = createArmorItem(Material.valueOf(config.getString("minion.armor.chestplate", "LEATHER_CHESTPLATE")), leatherColor);
                ItemStack leggings = createArmorItem(Material.valueOf(config.getString("minion.armor.leggings", "LEATHER_LEGGINGS")), leatherColor);
                ItemStack boots = createArmorItem(Material.valueOf(config.getString("minion.armor.boots", "LEATHER_BOOTS")), leatherColor);
                
                int inventorySize = config.getInt("minion.inventory-size", plugin.getGeneralSettings().getInt("minions.inventory-size", 9)); // Load inventory size from minion config, fallback to main config, then Minion default

                MinionType type = new MinionType(id, displayName, actionDelay, blockToPlace, tool, helmet, chestplate, leggings, boots, leatherColor, inventorySize);
                minionTypes.put(id, type);
                plugin.getLogger().info("Loaded minion type: " + id + " from " + file.getName());
            }
        }
    }

    private ItemStack createArmorItem(Material material, Color color) {
        if (material == null) return null;
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta instanceof LeatherArmorMeta && color != null) {
            LeatherArmorMeta leatherMeta = (LeatherArmorMeta) meta;
            leatherMeta.setColor(color);
            item.setItemMeta(leatherMeta);
        }
        return item;
    }

    public Minion createMinionObject(UUID owner, MinionType type, Location location) {
        Minion minion = new Minion(plugin, owner, type.getId(), location); // Pass plugin instance
        playerMinions.computeIfAbsent(owner, k -> new ArrayList<>()).add(minion);
        if (debugMode) plugin.getLogger().info("DEBUG: Created minion object for " + type.getDisplayName() + " at " + location.toVector());
        return minion;
    }

    public void spawnMinionEntity(Minion minion) {
        MinionType type = minion.getType();
        if (type == null) {
            plugin.getLogger().warning("Attempted to spawn entity for minion with unknown type ID: " + minion.getTypeId());
            return;
        }
        if (minion.getLocation().getWorld() == null) {
            plugin.getLogger().warning("Attempted to spawn minion in unloaded world: " + minion.getLocation().getWorld());
            return;
        }

        // Remove existing entity if it somehow persists
        if (minion.getEntity() != null) {
            minion.getEntity().remove();
            if (debugMode) plugin.getLogger().info("DEBUG: Removed old entity for minion " + type.getDisplayName());
        }

        ArmorStand as = (ArmorStand) minion.getLocation().getWorld().spawnEntity(minion.getLocation().clone().add(0.5, 0, 0.5), EntityType.ARMOR_STAND);
        as.setGravity(false);
        as.setCanPickupItems(false);
        as.setCustomName(type.getDisplayName());
        as.setCustomNameVisible(true);
        as.setSmall(true);
        
        // Equip armor and tool, with null checks
        if (type.getHelmet() != null) as.getEquipment().setHelmet(type.getHelmet());
        if (type.getChestplate() != null) as.getEquipment().setChestplate(type.getChestplate());
        if (type.getLeggings() != null) as.getEquipment().setLeggings(type.getLeggings());
        if (type.getBoots() != null) as.getEquipment().setBoots(type.getBoots());
        if (type.getTool() != null) as.getEquipment().setItemInMainHand(type.getTool());

        minion.setEntity(as); // Link the spawned entity to the Minion object
        if (debugMode) plugin.getLogger().info("DEBUG: Spawned and equipped entity for " + type.getDisplayName() + " at " + minion.getLocation().toVector());
    }

    public Minion getMinionFromEntity(ArmorStand armorStand) {
        for (List<Minion> minions : playerMinions.values()) {
            for (Minion minion : minions) {
                if (minion.getEntity() != null && minion.getEntity().getUniqueId().equals(armorStand.getUniqueId())) {
                    return minion;
                }
            }
        }
        return null;
    }

    public ItemStack createMinionItem(MinionType type) {
        ItemStack item = new ItemStack(Material.ARMOR_STAND);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.YELLOW + type.getDisplayName() + " Minion");
            meta.setLore(Collections.singletonList(ChatColor.GRAY + "Place this to summon your minion!"));
            meta.getPersistentDataContainer().set(minionTypeIdKey, PersistentDataType.STRING, type.getId());
            item.setItemMeta(meta);
        }
        return item;
    }
    
    public MinionType getMinionType(String id) { return minionTypes.get(id); }
    public Collection<MinionType> getAllMinionTypes() { return minionTypes.values(); }
    public List<Minion> getPlayerMinions(UUID uuid) { return playerMinions.getOrDefault(uuid, new ArrayList<>()); }
    public Map<UUID, List<Minion>> getAllMinions() { return playerMinions; }
    public void removeMinion(Minion minion) {
        if (minion.getEntity() != null) minion.getEntity().remove();
        // Remove from the list of minions for the owner
        if (playerMinions.containsKey(minion.getOwner())) {
            playerMinions.get(minion.getOwner()).remove(minion);
            // If the list becomes empty, remove the owner entry
            if (playerMinions.get(minion.getOwner()).isEmpty()) {
                playerMinions.remove(minion.getOwner());
            }
        }
        if (debugMode) plugin.getLogger().info("DEBUG: Removed minion " + minion.getTypeId() + " for owner " + minion.getOwner());
    }

    public boolean isMinionsEnabled() {
        return minionsEnabled;
    }

    public boolean isDebugMode() {
        return debugMode;
    }

    public void reloadMinions() {
        // Remove all existing minion entities before reloading types
        for (List<Minion> minions : playerMinions.values()) {
            for (Minion minion : minions) {
                if (minion.getEntity() != null) {
                    minion.getEntity().remove();
                }
            }
        }
        playerMinions.clear(); // Clear all tracked minions

        loadMinionTypes(); // Reload types and settings
        
        // Re-spawn entities for any minions that were previously loaded (e.g., from playerdata)
        // This part needs to be handled by PlayerData.loadPlayerData for online players,
        // or when players log in. For a full reload, we'd need to re-load all player data.
        // For now, this just reloads the types.
    }

    public void saveMinions() {
        minionsDataConfig.set("minions", null); // Clear previous data
        ConfigurationSection minionsSection = minionsDataConfig.createSection("minions");
        int i = 0;
        for (Map.Entry<UUID, List<Minion>> playerEntry : playerMinions.entrySet()) {
            for (Minion minion : playerEntry.getValue()) {
                String key = "minion_" + i++;
                minionsSection.set(key + ".owner", minion.getOwner().toString());
                minionsSection.set(key + ".typeId", minion.getTypeId());
                minionsSection.set(key + ".location", minion.getLocation());
                minionsSection.set(key + ".linkedChest", minion.getLinkedChest());
                minionsSection.set(key + ".lastActionTime", minion.getLastActionTime());
                minionsSection.set(key + ".inventoryContents", Arrays.asList(minion.getInventoryContents()));
                if (minion.getEntity() != null) {
                    minionsSection.set(key + ".entityUUID", minion.getEntity().getUniqueId().toString());
                }
            }
        }
        try {
            minionsDataConfig.save(minionsDataFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save minions.yml", e);
        }
    }

    public void loadMinions() {
        playerMinions.clear();
        minionsDataConfig = YamlConfiguration.loadConfiguration(minionsDataFile); // Reload config

        ConfigurationSection minionsSection = minionsDataConfig.getConfigurationSection("minions");
        if (minionsSection != null) {
            for (String key : minionsSection.getKeys(false)) {
                try {
                    UUID owner = UUID.fromString(minionsSection.getString(key + ".owner"));
                    String typeId = minionsSection.getString(key + ".typeId");
                    Location location = minionsSection.getLocation(key + ".location");
                    Location linkedChest = minionsSection.getLocation(key + ".linkedChest");
                    long lastActionTime = minionsSection.getLong(key + ".lastActionTime");
                    List<ItemStack> inventoryList = (List<ItemStack>) minionsSection.getList(key + ".inventoryContents");
                    ItemStack[] inventoryContents = inventoryList != null ? inventoryList.toArray(new ItemStack[0]) : new ItemStack[0];
                    String entityUUIDString = minionsSection.getString(key + ".entityUUID");
                    UUID entityUUID = entityUUIDString != null ? UUID.fromString(entityUUIDString) : null;

                    if (typeId == null || location == null) {
                        plugin.getLogger().warning("Skipping minion '" + key + "' due to missing typeId or location.");
                        continue;
                    }

                    Minion minion = new Minion(plugin, owner, typeId, location, linkedChest, lastActionTime, inventoryContents);
                    playerMinions.computeIfAbsent(owner, k -> new ArrayList<>()).add(minion);

                    // Re-spawn entity on the main thread
                    if (location.getWorld() != null && location.getChunk().isLoaded()) {
                        new BukkitRunnable() {
                            @Override
                            public void run() {
                                // Attempt to find existing entity first
                                if (entityUUID != null) {
                                    org.bukkit.entity.Entity existingEntity = Bukkit.getEntity(entityUUID);
                                    if (existingEntity instanceof ArmorStand) {
                                        minion.setEntity((ArmorStand) existingEntity);
                                        if (debugMode) plugin.getLogger().info("DEBUG: Re-linked existing ArmorStand for minion " + typeId + " at " + location.toVector());
                                        return;
                                    }
                                }
                                // If not found or invalid, spawn a new one
                                spawnMinionEntity(minion);
                                if (debugMode) plugin.getLogger().info("DEBUG: Spawned new ArmorStand for minion " + typeId + " at " + location.toVector());
                            }
                        }.runTask(plugin);
                    } else {
                        plugin.getLogger().warning("Minion at " + location.toVector() + " could not have its entity spawned/re-linked because its world/chunk is not loaded.");
                    }

                } catch (IllegalArgumentException e) {
                    plugin.getLogger().log(Level.SEVERE, "Failed to load minion '" + key + "' due to invalid UUID or type format: " + e.getMessage(), e);
                } catch (Exception e) {
                    plugin.getLogger().log(Level.SEVERE, "An unexpected error occurred while loading minion '" + key + "': " + e.getMessage(), e);
                }
            }
        }
    }
}
