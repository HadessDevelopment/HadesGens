package com.hadesdc.hadesGens.playershops;

import com.hadesdc.hadesGens.HadesGens;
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
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.EulerAngle;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

public class PlayerShopManager {

    private final HadesGens plugin;
    private final Map<Location, PlayerShop> shops = new HashMap<>();
    private final NamespacedKey shopTagKey;
    private File shopsFile;
    private FileConfiguration shopsConfig;
    private final Map<UUID, BukkitTask> spinningTasks = new HashMap<>(); // To store spinning tasks

    public PlayerShopManager(HadesGens plugin) {
        this.plugin = plugin;
        this.shopTagKey = new NamespacedKey(plugin, "player_shop_tag");
        loadShops();
    }

    public void loadShops() {
        shops.clear();
        shopsFile = new File(plugin.getDataFolder(), "playershops.yml");
        if (!shopsFile.exists()) {
            try {
                shopsFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not create playershops.yml", e);
                return; // Exit if file cannot be created
            }
        }

        // Add check to ensure shopsFile is actually a file
        if (!shopsFile.isFile()) {
            plugin.getLogger().log(Level.WARNING, "playershops.yml is not a file or is a directory. Skipping shop loading.");
            return;
        }

        shopsConfig = YamlConfiguration.loadConfiguration(shopsFile);

        ConfigurationSection shopsSection = shopsConfig.getConfigurationSection("shops");
        if (shopsSection != null) {
            for (String key : shopsSection.getKeys(false)) {
                try {
                    Location chestLocation = shopsSection.getLocation(key + ".chestLocation");
                    if (chestLocation == null) {
                        plugin.getLogger().log(Level.WARNING, "Skipping shop '" + key + "' due to missing chestLocation.");
                        continue;
                    }

                    String ownerUUIDString = shopsSection.getString(key + ".owner");
                    if (ownerUUIDString == null) {
                        plugin.getLogger().log(Level.WARNING, "Skipping shop '" + key + "' due to missing owner UUID.");
                        continue;
                    }
                    UUID owner = UUID.fromString(ownerUUIDString);

                    ItemStack itemForSale = shopsSection.getItemStack(key + ".itemForSale");
                    if (itemForSale == null) {
                        plugin.getLogger().log(Level.WARNING, "Skipping shop '" + key + "' due to missing itemForSale.");
                        continue;
                    }

                    double price = shopsSection.getDouble(key + ".price");
                    int quantity = shopsSection.getInt(key + ".quantity");
                    String itemDisplayName = shopsSection.getString(key + ".itemDisplayName");
                    if (itemDisplayName == null) {
                        plugin.getLogger().log(Level.WARNING, "Skipping shop '" + key + "' due to missing itemDisplayName.");
                        continue;
                    }

                    String armorStandUUIDString = shopsSection.getString(key + ".armorStandUUID");
                    UUID armorStandUUID = null;
                    if (armorStandUUIDString != null) {
                        armorStandUUID = UUID.fromString(armorStandUUIDString);
                    } else {
                        plugin.getLogger().log(Level.WARNING, "Shop '" + key + "' has no armorStandUUID. A new one will be generated on spawn.");
                    }

                    double earnings = shopsSection.getDouble(key + ".earnings", 0.0);

                    PlayerShop shop = new PlayerShop(owner, chestLocation, itemForSale, price, quantity, itemDisplayName);
                    shop.setArmorStandUUID(armorStandUUID); // This can be null, spawnShopDisplay will handle it
                    shop.setEarnings(earnings);
                    new BukkitRunnable() {
                        @Override
                        public void run() {
                            spawnShopDisplay(shop);
                        }
                    }.runTask(plugin);
                    shops.put(chestLocation, shop);
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().log(Level.SEVERE, "Failed to load shop '" + key + "' due to invalid UUID format: " + e.getMessage(), e);
                } catch (Exception e) {
                    plugin.getLogger().log(Level.SEVERE, "An unexpected error occurred while loading shop '" + key + "': " + e.getMessage(), e);
                }
            }
        }
    }

    public void saveShops() {
        shopsConfig.set("shops", null);
        ConfigurationSection shopsSection = shopsConfig.createSection("shops");
        int i = 0;
        for (PlayerShop shop : shops.values()) {
            String key = "shop_" + i++;
            shopsSection.set(key + ".owner", shop.getOwner().toString());
            shopsSection.set(key + ".chestLocation", shop.getChestLocation());
            shopsSection.set(key + ".itemForSale", shop.getItemForSale());
            shopsSection.set(key + ".price", shop.getPrice());
            shopsSection.set(key + ".quantity", shop.getQuantity());
            shopsSection.set(key + ".itemDisplayName", shop.getItemDisplayName());
            if (shop.getArmorStandUUID() != null) {
                shopsSection.set(key + ".armorStandUUID", shop.getArmorStandUUID().toString());
            } else {
                plugin.getLogger().log(Level.WARNING, "Shop at " + shop.getChestLocation().toVector() + " has no ArmorStand UUID to save.");
            }
            shopsSection.set(key + ".earnings", shop.getEarnings());
        }
        try {
            shopsConfig.save(shopsFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save playershops.yml", e);
        }
    }

    public void addShop(PlayerShop shop) {
        shops.put(shop.getChestLocation(), shop);
        new BukkitRunnable() {
            @Override
            public void run() {
                spawnShopDisplay(shop);
            }
        }.runTask(plugin);
    }

    public void removeShop(Location chestLocation) {
        PlayerShop shop = shops.remove(chestLocation);
        if (shop != null) {
            new BukkitRunnable() {
                @Override
                public void run() {
                    removeShopDisplay(shop);
                }
            }.runTask(plugin);
        }
    }

    public PlayerShop getShop(Location chestLocation) {
        return shops.get(chestLocation);
    }

    public Map<Location, PlayerShop> getShops() {
        return shops;
    }

    public void spawnShopDisplay(PlayerShop shop) {
        if (plugin.isDebugMode()) plugin.getLogger().info("DEBUG: Spawning shop display for shop at " + shop.getChestLocation().toVector());
        removeShopDisplay(shop); // Ensure any old display is removed

        Location displayLoc = shop.getChestLocation().clone().add(0.5, 0.5, 0.5); // Lowered Y for smaller stand
        ArmorStand as = (ArmorStand) displayLoc.getWorld().spawnEntity(displayLoc, EntityType.ARMOR_STAND);

        as.setGravity(false);
        as.setSmall(true); // Changed to small
        as.setVisible(false);
        as.setCustomNameVisible(true);
        as.setMarker(true);
        as.setBasePlate(false);
        as.setArms(true);
        as.setRotation(0, 0);

        as.getPersistentDataContainer().set(shopTagKey, PersistentDataType.STRING, "true");
        as.getEquipment().setHelmet(shop.getItemForSale());
        as.setCustomName(ChatColor.GOLD + shop.getItemDisplayName() + ChatColor.GRAY + " x" + shop.getQuantity() + " for $" + String.format("%.2f", shop.getPrice()));

        shop.setArmorStandUUID(as.getUniqueId());
        if (plugin.isDebugMode()) plugin.getLogger().info("DEBUG: Shop display spawned with UUID: " + as.getUniqueId());

        // Start spinning task
        startSpinningTask(as);
    }

    public void updateShopDisplay(PlayerShop shop) {
        if (plugin.isDebugMode()) plugin.getLogger().info("DEBUG: Updating shop display for shop at " + shop.getChestLocation().toVector());
        UUID asUUID = shop.getArmorStandUUID();
        if (asUUID == null) {
            spawnShopDisplay(shop); // Re-spawn if UUID is null
            return;
        }

        Entity entity = Bukkit.getEntity(asUUID);
        if (entity instanceof ArmorStand) {
            ArmorStand as = (ArmorStand) entity;
            as.getEquipment().setHelmet(shop.getItemForSale());
            as.setCustomName(ChatColor.GOLD + shop.getItemDisplayName() + ChatColor.GRAY + " x" + shop.getQuantity() + " for $" + String.format("%.2f", shop.getPrice()));
            if (plugin.isDebugMode()) plugin.getLogger().info("DEBUG: Shop display updated for UUID: " + as.getUniqueId());
            // Ensure spinning task is still running
            if (!spinningTasks.containsKey(as.getUniqueId()) || spinningTasks.get(as.getUniqueId()).isCancelled()) {
                startSpinningTask(as);
            }
        } else {
            if (plugin.isDebugMode()) plugin.getLogger().info("DEBUG: Existing ArmorStand not found or invalid, re-spawning.");
            removeShopDisplay(shop); // Remove old task if entity is gone
            spawnShopDisplay(shop);
        }
    }

    public void removeShopDisplay(PlayerShop shop) {
        if (plugin.isDebugMode()) plugin.getLogger().info("DEBUG: Removing shop display for shop at " + shop.getChestLocation().toVector());
        UUID asUUID = shop.getArmorStandUUID();
        if (asUUID != null) {
            // Cancel spinning task
            if (spinningTasks.containsKey(asUUID)) {
                spinningTasks.get(asUUID).cancel();
                spinningTasks.remove(asUUID);
            }

            Entity entity = Bukkit.getEntity(asUUID);
            if (entity instanceof ArmorStand && entity.getPersistentDataContainer().has(shopTagKey, PersistentDataType.STRING)) {
                entity.remove();
                if (plugin.isDebugMode()) plugin.getLogger().info("DEBUG: Shop display with UUID " + asUUID + " removed.");
            }
        }
    }

    private void startSpinningTask(ArmorStand as) {
        if (spinningTasks.containsKey(as.getUniqueId()) && !spinningTasks.get(as.getUniqueId()).isCancelled()) {
            spinningTasks.get(as.getUniqueId()).cancel(); // Cancel existing task if any
        }

        BukkitTask task = new BukkitRunnable() {
            float yaw = 0;
            @Override
            public void run() {
                if (!as.isValid() || as.isDead()) {
                    this.cancel();
                    spinningTasks.remove(as.getUniqueId());
                    return;
                }
                yaw += 5; // Rotate by 5 degrees each tick
                if (yaw >= 360) yaw -= 360;
                as.setRotation(yaw, 0);
            }
        }.runTaskTimer(plugin, 0L, 1L); // Run every tick (1L)

        spinningTasks.put(as.getUniqueId(), task);
    }
}
