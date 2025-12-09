package com.hadesdc.hadesGens.listeners;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.island.upgrades.IslandUpgradeManager;
import com.hadesdc.hadesGens.island.upgrades.IslandUpgradeType;
import com.hadesdc.hadesGens.items.CustomItemManager;
import com.hadesdc.hadesGens.mobcoins.MobcoinManager;
import com.hadesdc.hadesGens.skyblock.Island;
import com.hadesdc.hadesGens.spawners.SpawnerManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.SpawnerSpawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MobListener implements Listener {

    private final HadesGens plugin;
    private final MobcoinManager mobcoinManager;
    private final SpawnerManager spawnerManager;
    private final CustomItemManager customItemManager;
    private final IslandUpgradeManager islandUpgradeManager;
    private final Random random = new Random();
    private FileConfiguration mobcoinConfig;

    public MobListener(HadesGens plugin) {
        this.plugin = plugin;
        this.mobcoinManager = plugin.getMobcoinManager();
        this.spawnerManager = plugin.getSpawnerManager();
        this.customItemManager = plugin.getCustomItemManager();
        this.islandUpgradeManager = plugin.getIslandUpgradeManager();
        loadMobcoinConfig();
    }

    public void loadMobcoinConfig() {
        File configFile = new File(plugin.getDataFolder(), "mobcoins/settings.yml");
        if (!configFile.exists()) {
            plugin.saveResource("mobcoins/settings.yml", false);
        }
        mobcoinConfig = YamlConfiguration.loadConfiguration(configFile);
    }

    @EventHandler
    public void onSpawnerSpawn(SpawnerSpawnEvent event) {
        CreatureSpawner spawner = event.getSpawner();
        
        // Daylight Hunter Upgrade Logic
        if (spawnerManager.getUpgradeLevel(spawner, "DAYLIGHT_HUNTER") > 0) {
            World world = spawner.getWorld();
            long originalTime = world.getTime();
            world.setTime(14000); // Set time to night for the spawn check
            // The spawn happens here, between the time change and the reset
            Bukkit.getScheduler().runTask(plugin, () -> world.setTime(originalTime)); // Reset time on the next tick
        }

        event.setCancelled(false);

        int stackSize = spawnerManager.getStackSize(spawner);
        LivingEntity spawnedEntity = (LivingEntity) event.getEntity();

        Location spawnLoc = event.getLocation().clone().add(0.5, 0.5, 0.5);
        spawnedEntity.teleport(spawnLoc);

        spawnedEntity.getPersistentDataContainer().set(spawnerManager.getSpawnerStackKey(), PersistentDataType.INTEGER, stackSize);
        spawnedEntity.getPersistentDataContainer().set(new NamespacedKey(plugin, "spawner_location"), PersistentDataType.STRING, spawner.getLocation().toString());


        if (stackSize > 1) {
            String entityName = spawnedEntity.getType().name().replace("_", " ");
            spawnedEntity.setCustomName(ChatColor.GOLD + "" + ChatColor.BOLD + entityName.toUpperCase() + ChatColor.RESET + ChatColor.GRAY + " x" + stackSize);
            spawnedEntity.setCustomNameVisible(true);
        }

        spawnerManager.addActiveSpawnerMob(spawnedEntity.getUniqueId());

        if (spawnerManager.getUpgradeLevel(spawner, "EMPOWERED") > 0) {
            String prefix = ChatColor.translateAlternateColorCodes('&', mobcoinConfig.getString("mob-variants.empowered.name-prefix", "&c&lEmpowered "));
            spawnedEntity.setCustomName(prefix + spawnedEntity.getName());
            spawnedEntity.getPersistentDataContainer().set(new NamespacedKey(plugin, "is_empowered"), PersistentDataType.BYTE, (byte) 1);

            double healthMultiplier = mobcoinConfig.getDouble("mob-variants.empowered.health-multiplier", 2.0);
            spawnedEntity.getAttribute(Attribute.MAX_HEALTH).setBaseValue(spawnedEntity.getAttribute(Attribute.MAX_HEALTH).getBaseValue() * healthMultiplier);
            spawnedEntity.setHealth(spawnedEntity.getAttribute(Attribute.MAX_HEALTH).getBaseValue());

            double damageMultiplier = mobcoinConfig.getDouble("mob-variants.empowered.damage-multiplier", 1.5);
            if (spawnedEntity.getAttribute(Attribute.ATTACK_DAMAGE) != null) {
                spawnedEntity.getAttribute(Attribute.ATTACK_DAMAGE).setBaseValue(spawnedEntity.getAttribute(Attribute.ATTACK_DAMAGE).getBaseValue() * damageMultiplier);
            }
        }

        long fuelTime = spawnerManager.getFuelTime(spawner);
        int originalDelay = spawner.getDelay();
        int newDelay = originalDelay;

        if (fuelTime > 0) {
            spawnerManager.consumeFuelTime(spawner, originalDelay / 20);
            int speedLevel = spawnerManager.getUpgradeLevel(spawner, "SPEED");
            if (speedLevel > 0) {
                double reduction = spawnerManager.getUpgradeValue("SPEED", speedLevel);
                newDelay = (int) (originalDelay * (1 - reduction));
            }
        } else {
            newDelay = originalDelay * 2;
        }
        
        spawner.setDelay(Math.max(1, newDelay));
        spawner.update();
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player) || !(event.getEntity() instanceof LivingEntity)) return;

        Player player = (Player) event.getDamager();
        LivingEntity damagedEntity = (LivingEntity) event.getEntity();
        ItemStack weapon = player.getInventory().getItemInMainHand();

        if (weapon != null && weapon.hasItemMeta()) {
            ItemMeta meta = weapon.getItemMeta();
            String itemId = meta.getPersistentDataContainer().get(customItemManager.customItemIdKey, PersistentDataType.STRING);
            Integer tier = meta.getPersistentDataContainer().get(customItemManager.itemTierKey, PersistentDataType.INTEGER);

            if (itemId != null && itemId.equals("coinhunter_sword") && tier != null) {
                double damageBonus = customItemManager.getSwordBonusForTier(tier);
                event.setDamage(event.getDamage() * (1 + damageBonus));
                if (tier >= 10) {
                    event.setDamage(1000);
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onEntityDeath(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        Integer originalStackSize = entity.getPersistentDataContainer().get(spawnerManager.getSpawnerStackKey(), PersistentDataType.INTEGER);

        if (originalStackSize == null || originalStackSize <= 0) {
            return;
        }

        spawnerManager.removeActiveSpawnerMob(entity.getUniqueId());
        event.setDroppedExp(0);
        List<ItemStack> drops = new ArrayList<>(event.getDrops());
        event.getDrops().clear();

        Player killer = entity.getKiller();
        if (killer != null) {
            handleMobcoinDrops(killer, entity);
        }

        handleStackedMobDeath(entity, originalStackSize, drops);
    }

    private void handleMobcoinDrops(Player killer, LivingEntity entity) {
        double baseMobcoinValue = mobcoinConfig.getDouble("mob-values." + entity.getType().name(), mobcoinConfig.getDouble("mob-values.DEFAULT", 1.0));
        double bonusMultiplier = getArmorBonus(killer);

        String spawnerLocString = entity.getPersistentDataContainer().get(new NamespacedKey(plugin, "spawner_location"), PersistentDataType.STRING);
        if (spawnerLocString != null) {
            try {
                Location spawnerLoc = Bukkit.getWorld(entity.getWorld().getName()).getBlockAt(Integer.parseInt(spawnerLocString.split("x=")[1].split(",")[0]), Integer.parseInt(spawnerLocString.split("y=")[1].split(",")[0]), Integer.parseInt(spawnerLocString.split("z=")[1].split(",")[0])).getLocation();
                if (spawnerLoc.getBlock().getState() instanceof CreatureSpawner) {
                    CreatureSpawner spawner = (CreatureSpawner) spawnerLoc.getBlock().getState();
                    int efficiencyLevel = spawnerManager.getUpgradeLevel(spawner, "EFFICIENCY");
                    if (efficiencyLevel > 0) {
                        bonusMultiplier += spawnerManager.getUpgradeValue("EFFICIENCY", efficiencyLevel);
                    }
                }
            } catch (Exception e) {
                // Ignore parsing errors, just means we can't apply efficiency
            }
        }

        double mobcoinsToGive = baseMobcoinValue * (1.0 + bonusMultiplier); 

        if (entity.getPersistentDataContainer().has(new NamespacedKey(plugin, "is_empowered"), PersistentDataType.BYTE)) {
            mobcoinsToGive *= mobcoinConfig.getDouble("mob-variants.empowered.mobcoin-multiplier", 2.5);
        }

        mobcoinManager.addMobcoins(killer.getUniqueId(), mobcoinsToGive);
        killer.sendMessage(ChatColor.GOLD + "+ " + String.format("%.2f", mobcoinsToGive) + " Mobcoin(s)");

        int dropChance = mobcoinConfig.getInt("upgrade-fragment-drop-chance", 300);
        if (random.nextInt(dropChance) == 0) {
            killer.getInventory().addItem(customItemManager.createArmorUpgradeFragment());
            killer.sendMessage(ChatColor.LIGHT_PURPLE + "You found an Armor Upgrade Fragment!");
        }
    }

    private void handleStackedMobDeath(LivingEntity entity, int originalStackSize, List<ItemStack> drops) {
        int remainingStackSize = originalStackSize - 1;

        if (remainingStackSize > 0) {
            LivingEntity newEntity = (LivingEntity) entity.getWorld().spawnEntity(entity.getLocation(), entity.getType());
            newEntity.getPersistentDataContainer().set(spawnerManager.getSpawnerStackKey(), PersistentDataType.INTEGER, remainingStackSize);
            
            String entityName = newEntity.getType().name().replace("_", " ");
            newEntity.setCustomName(ChatColor.GOLD + "" + ChatColor.BOLD + entityName.toUpperCase() + ChatColor.RESET + ChatColor.GRAY + " x" + remainingStackSize);
            newEntity.setCustomNameVisible(true);
            
            spawnerManager.addActiveSpawnerMob(newEntity.getUniqueId());
        }

        for (ItemStack drop : drops) {
            entity.getWorld().dropItemNaturally(entity.getLocation(), drop);
        }
    }

    private double getArmorBonus(Player player) {
        double totalBonus = 0;
        for (ItemStack armorPiece : player.getInventory().getArmorContents()) {
            if (armorPiece != null && armorPiece.hasItemMeta()) {
                ItemMeta meta = armorPiece.getItemMeta();
                String customId = meta.getPersistentDataContainer().get(customItemManager.customItemIdKey, PersistentDataType.STRING);
                Integer tier = meta.getPersistentDataContainer().get(customItemManager.itemTierKey, PersistentDataType.INTEGER);

                if (customId != null && customId.startsWith("coinhunter_") && !customId.equals("coinhunter_sword") && tier != null) {
                    String armorType = customId.replace("coinhunter_", "");
                    totalBonus += customItemManager.getArmorBonusForTier(armorType, tier);
                }
            }
        }
        return totalBonus;
    }
}
