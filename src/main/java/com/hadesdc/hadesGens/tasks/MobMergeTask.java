package com.hadesdc.hadesGens.tasks;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.spawners.SpawnerManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.UUID;

public class MobMergeTask extends BukkitRunnable {

    private final HadesGens plugin;
    private final SpawnerManager spawnerManager;
    private final double mergeRadius;
    private final int maxStackSize;
    private final NamespacedKey empoweredKey;

    public MobMergeTask(HadesGens plugin) {
        this.plugin = plugin;
        this.spawnerManager = plugin.getSpawnerManager();
        this.mergeRadius = spawnerManager.getMergeRadius();
        this.maxStackSize = spawnerManager.getMaxStackSize();
        this.empoweredKey = new NamespacedKey(plugin, "is_empowered");
    }

    @Override
    public void run() {
        // Iterate over a copy to allow safe removal
        Iterator<UUID> mobIterator = new ArrayList<>(spawnerManager.getActiveSpawnerMobs()).iterator();
        while (mobIterator.hasNext()) {
            UUID mobUUID = mobIterator.next();
            LivingEntity currentMob = (LivingEntity) Bukkit.getEntity(mobUUID);

            if (currentMob == null || !currentMob.isValid() || currentMob.isDead()) {
                spawnerManager.removeActiveSpawnerMob(mobUUID); // Remove invalid or dead mobs from tracking
                continue;
            }

            if (!currentMob.getLocation().getChunk().isLoaded()) {
                continue;
            }

            Integer currentStackSize = currentMob.getPersistentDataContainer().get(spawnerManager.getSpawnerStackKey(), PersistentDataType.INTEGER);
            if (currentStackSize == null) {
                spawnerManager.removeActiveSpawnerMob(mobUUID);
                continue;
            }

            if (currentStackSize >= maxStackSize) continue;

            boolean isCurrentMobEmpowered = currentMob.getPersistentDataContainer().has(empoweredKey, PersistentDataType.BYTE);

            Collection<Entity> nearbyEntities = currentMob.getNearbyEntities(mergeRadius, mergeRadius, mergeRadius);

            for (Entity nearbyEntity : nearbyEntities) {
                if (!(nearbyEntity instanceof LivingEntity)) continue;
                if (!nearbyEntity.getPersistentDataContainer().has(spawnerManager.getSpawnerStackKey(), PersistentDataType.INTEGER)) continue;
                if (nearbyEntity.getUniqueId().equals(currentMob.getUniqueId())) continue;
                if (nearbyEntity.getType() != currentMob.getType()) continue;

                LivingEntity nearbyMob = (LivingEntity) nearbyEntity;
                boolean isNearbyMobEmpowered = nearbyMob.getPersistentDataContainer().has(empoweredKey, PersistentDataType.BYTE);

                // Ensure both mobs are of the same variant (both empowered or both normal)
                if (isCurrentMobEmpowered != isNearbyMobEmpowered) continue;

                if (!nearbyMob.isValid() || nearbyMob.isDead()) {
                    spawnerManager.removeActiveSpawnerMob(nearbyMob.getUniqueId());
                    continue;
                }

                Integer nearbyStackSize = nearbyMob.getPersistentDataContainer().get(spawnerManager.getSpawnerStackKey(), PersistentDataType.INTEGER);
                if (nearbyStackSize == null) {
                    spawnerManager.removeActiveSpawnerMob(nearbyMob.getUniqueId());
                    continue;
                }

                int totalStackSize = currentStackSize + nearbyStackSize;
                if (totalStackSize > maxStackSize) {
                    currentMob.getPersistentDataContainer().set(spawnerManager.getSpawnerStackKey(), PersistentDataType.INTEGER, maxStackSize);
                    updateMobName(currentMob, maxStackSize);
                    
                    nearbyMob.getPersistentDataContainer().set(spawnerManager.getSpawnerStackKey(), PersistentDataType.INTEGER, totalStackSize - maxStackSize);
                    updateMobName(nearbyMob, totalStackSize - maxStackSize);
                } else {
                    currentMob.getPersistentDataContainer().set(spawnerManager.getSpawnerStackKey(), PersistentDataType.INTEGER, totalStackSize);
                    updateMobName(currentMob, totalStackSize);
                    nearbyMob.remove();
                    spawnerManager.removeActiveSpawnerMob(nearbyMob.getUniqueId());
                }
                currentStackSize = currentMob.getPersistentDataContainer().get(spawnerManager.getSpawnerStackKey(), PersistentDataType.INTEGER);
                if (currentStackSize >= maxStackSize) break;
            }
        }
    }

    private void updateMobName(LivingEntity mob, int stackSize) {
        String baseName;
        if (mob.getPersistentDataContainer().has(empoweredKey, PersistentDataType.BYTE)) {
            String prefix = ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mob-variants.empowered.name-prefix", "&c&lEmpowered "));
            baseName = prefix + mob.getType().name().replace("_", " ");
        } else {
            baseName = mob.getType().name().replace("_", " ");
        }

        if (stackSize > 1) {
            mob.setCustomName(ChatColor.GOLD + "" + ChatColor.BOLD + baseName.toUpperCase() + ChatColor.RESET + ChatColor.GRAY + " x" + stackSize);
            mob.setCustomNameVisible(true);
        } else {
            // If not empowered, hide the name. If empowered, keep the name visible without the stack count.
            if (mob.getPersistentDataContainer().has(empoweredKey, PersistentDataType.BYTE)) {
                mob.setCustomName(baseName);
                mob.setCustomNameVisible(true);
            } else {
                mob.setCustomNameVisible(false);
            }
        }
    }
}
