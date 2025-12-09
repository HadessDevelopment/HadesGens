package com.hadesdc.hadesGens.tasks;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.island.upgrades.IslandUpgradeManager;
import com.hadesdc.hadesGens.island.upgrades.IslandUpgradeType;
import com.hadesdc.hadesGens.minions.Minion;
import com.hadesdc.hadesGens.minions.MinionGUI;
import com.hadesdc.hadesGens.minions.MinionManager;
import com.hadesdc.hadesGens.minions.MinionType;
import com.hadesdc.hadesGens.skyblock.Island;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.ArmorStand;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.EulerAngle;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Random;

public class MinionTask extends BukkitRunnable {

    private final HadesGens plugin;
    private final MinionManager minionManager;
    private final IslandUpgradeManager islandUpgradeManager;
    private final Random random = new Random();
    private final long minionArmSwingDelay;
    private final int cropGrowthAcceleratorAmount;

    public MinionTask(HadesGens plugin) {
        this.plugin = plugin;
        this.minionManager = plugin.getMinionManager();
        this.islandUpgradeManager = plugin.getIslandUpgradeManager();
        this.minionArmSwingDelay = plugin.getGeneralSettings().getLong("minions.arm-swing-animation-delay", 10L);
        this.cropGrowthAcceleratorAmount = plugin.getGeneralSettings().getInt("minions.crop-growth-accelerator-amount", 1);
    }

    @Override
    public void run() {
        if (!minionManager.isMinionsEnabled()) {
            return;
        }

        long currentTime = System.currentTimeMillis();
        minionManager.getAllMinions().values().forEach(minionList -> {
            new ArrayList<>(minionList).forEach(minion -> {
                if (minion.getEntity() == null || minion.getType() == null) {
                    if (plugin.isDebugMode()) { // Changed to plugin.isDebugMode()
                        plugin.getLogger().info("DEBUG: Minion " + minion.getTypeId() + " at " + minion.getLocation().toVector() + " skipped (entity or type is null)");
                    }
                    return;
                }

                if (!minion.getLocation().getChunk().isLoaded()) {
                    if (plugin.isDebugMode()) { // Changed to plugin.isDebugMode()
                        plugin.getLogger().info("DEBUG: Minion " + minion.getTypeId() + " at " + minion.getLocation().toVector() + " skipped (chunk not loaded)");
                    }
                    return;
                }

                if (currentTime - minion.getLastActionTime() > minion.getType().getActionDelay()) {
                    performAction(minion);
                    minion.setLastActionTime(currentTime);
                }
            });
        });
    }

    private void performAction(Minion minion) {
        ArmorStand as = minion.getEntity();
        if (as == null || !as.isValid()) {
            if (plugin.isDebugMode()) { // Changed to plugin.isDebugMode()
                plugin.getLogger().info("DEBUG: Minion " + minion.getTypeId() + " at " + minion.getLocation().toVector() + " skipped (ArmorStand is null or invalid)");
            }
            return;
        }

        MinionType type = minion.getType();
        if (type == null) {
            plugin.getLogger().warning("Minion at " + minion.getLocation().toVector() + " has a null MinionType. This indicates a configuration error.");
            return;
        }

        // Animation: Swing arm
        as.setRightArmPose(new EulerAngle(Math.toRadians(300), 0, 0));
        new BukkitRunnable() {
            @Override
            public void run() {
                as.setRightArmPose(EulerAngle.ZERO);
            }
        }.runTaskLater(plugin, minionArmSwingDelay); // Used plugin and configurable delay

        Block targetBlock = as.getLocation().getBlock().getRelative(as.getFacing().getOppositeFace());
        Material minionBlockToPlace = type.getBlockToPlace();

        boolean terrainPerfect = true;
        String terrainMessage = "";

        if (type.getId().contains("miner") || type.getId().contains("lumberjack")) {
            if (targetBlock.getType() != minionBlockToPlace && targetBlock.getType() != Material.AIR && targetBlock.getType() != Material.BEDROCK) {
                terrainPerfect = false;
                terrainMessage = "Expected " + minionBlockToPlace + " or AIR, found " + targetBlock.getType();
            }
        } else if (type.getId().contains("farmer")) {
            if (targetBlock.getType() != minionBlockToPlace && targetBlock.getType() != Material.FARMLAND) {
                terrainPerfect = false;
                terrainMessage = "Expected " + minionBlockToPlace + " or FARMLAND, found " + targetBlock.getType();
            }
        }

        if (!terrainPerfect) {
            as.setCustomName(type.getDisplayName() + ChatColor.RED + " (Terrain Not Perfect)");
            as.setCustomNameVisible(true);
            if (plugin.isDebugMode()) { // Changed to plugin.isDebugMode()
                plugin.getLogger().info("DEBUG: Minion " + type.getId() + " at " + minion.getLocation().toVector() + " has imperfect terrain: " + terrainMessage);
            }
            return;
        } else {
            as.setCustomName(type.getDisplayName());
            as.setCustomNameVisible(true);
        }

        if (plugin.isDebugMode()) { // Changed to plugin.isDebugMode()
            plugin.getLogger().info("DEBUG: Minion " + type.getId() + " at " + minion.getLocation().toVector() + " performing action on " + targetBlock.getType() + " at " + targetBlock.getLocation().toVector());
        }

        if (type.getId().contains("farmer")) {
            if (targetBlock.getBlockData() instanceof Ageable) {
                Ageable ageable = (Ageable) targetBlock.getBlockData();
                if (ageable.getAge() == ageable.getMaximumAge()) {
                    Collection<ItemStack> drops = targetBlock.getDrops();
                    depositItems(minion, drops);
                    targetBlock.setType(minionBlockToPlace);
                    if (plugin.isDebugMode()) { // Changed to plugin.isDebugMode()
                        plugin.getLogger().info("DEBUG: Minion " + type.getId() + " harvested " + minionBlockToPlace);
                    }
                } else {
                    // Apply Crop Growth Accelerator effect
                    Island island = plugin.getIslandManager().getIslandAt(targetBlock.getLocation());
                    if (island != null) {
                        int cropAcceleratorLevel = islandUpgradeManager.getTotalUpgradeLevel(island, IslandUpgradeType.CROP_GROWTH_ACCELERATOR);
                        if (cropAcceleratorLevel > 0) {
                            int newAge = ageable.getAge() + (cropGrowthAcceleratorAmount * cropAcceleratorLevel); // Use configurable amount
                            ageable.setAge(Math.min(ageable.getMaximumAge(), newAge));
                            targetBlock.setBlockData(ageable);
                            if (plugin.isDebugMode()) { // Changed to plugin.isDebugMode()
                                plugin.getLogger().info("DEBUG: Minion " + type.getId() + " accelerated crop growth to age " + ageable.getAge());
                            }
                        }
                    }
                }
            } else if (targetBlock.getType() == Material.FARMLAND) {
                targetBlock.setType(minionBlockToPlace);
                if (plugin.isDebugMode()) { // Changed to plugin.isDebugMode()
                    plugin.getLogger().info("DEBUG: Minion " + type.getId() + " planted " + minionBlockToPlace);
                }
            }
        } else { // Miner/Lumberjack logic
            if (targetBlock.getType() == minionBlockToPlace) {
                Collection<ItemStack> drops = targetBlock.getDrops(type.getTool());
                depositItems(minion, drops);
                targetBlock.setType(Material.AIR);
                if (plugin.isDebugMode()) { // Changed to plugin.isDebugMode()
                    plugin.getLogger().info("DEBUG: Minion " + type.getId() + " mined " + minionBlockToPlace + " at " + targetBlock.getLocation().toVector());
                }
            } else if (targetBlock.getType() == Material.AIR) {
                targetBlock.setType(minionBlockToPlace);
                if (plugin.isDebugMode()) { // Changed to plugin.isDebugMode()
                    plugin.getLogger().info("DEBUG: Minion " + type.getId() + " placed " + minionBlockToPlace + " at " + targetBlock.getLocation().toVector());
                }
            }
        }
    }

    private void depositItems(Minion minion, Collection<ItemStack> items) {
        for (ItemStack item : items) {
            if (minion.addItem(item)) {
                if (plugin.isDebugMode()) { // Changed to plugin.isDebugMode()
                    plugin.getLogger().info("DEBUG: Minion " + minion.getTypeId() + " added " + item.getAmount() + " " + item.getType() + " to internal inventory.");
                }
            } else {
                if (minion.getLinkedChest() != null && minion.getLinkedChest().getBlock().getState() instanceof Chest) {
                    Chest chest = (Chest) minion.getLinkedChest().getBlock().getState();
                    Inventory chestInventory = chest.getInventory();
                    HashMap<Integer, ItemStack> remaining = chestInventory.addItem(item);
                    if (plugin.isDebugMode()) { // Changed to plugin.isDebugMode()
                        plugin.getLogger().info("DEBUG: Minion " + minion.getTypeId() + " deposited " + (item.getAmount() - remaining.values().stream().mapToInt(ItemStack::getAmount).sum()) + " " + item.getType() + " to linked chest.");
                    }
                    for (ItemStack remainingItem : remaining.values()) {
                        minion.getLocation().getWorld().dropItemNaturally(minion.getLocation(), remainingItem);
                        if (plugin.isDebugMode()) { // Changed to plugin.isDebugMode()
                            plugin.getLogger().info("DEBUG: Minion " + minion.getTypeId() + " dropped " + remainingItem.getAmount() + " " + remainingItem.getType() + " on ground (chest full).");
                        }
                    }
                } else {
                    minion.getLocation().getWorld().dropItemNaturally(minion.getLocation(), item);
                    if (plugin.isDebugMode()) { // Changed to plugin.isDebugMode()
                        plugin.getLogger().info("DEBUG: Minion " + minion.getTypeId() + " dropped " + item.getAmount() + " " + item.getType() + " on ground (no chest or inventory full).");
                    }
                }
            }
        }
        // Ensure GUI update is on the main thread
        new BukkitRunnable() {
            @Override
            public void run() {
                MinionGUI.updateMinionInventoryGUI(minion);
            }
        }.runTask(plugin);
    }
}
