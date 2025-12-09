package com.hadesdc.hadesGens.listeners;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.spawners.SpawnerGUI;
import com.hadesdc.hadesGens.spawners.SpawnerManager;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public class SpawnerListener implements Listener {

    private final HadesGens plugin;
    private final SpawnerManager spawnerManager;
    private final SpawnerGUI spawnerGUI;

    public SpawnerListener(HadesGens plugin) {
        this.plugin = plugin;
        this.spawnerManager = plugin.getSpawnerManager();
        this.spawnerGUI = new SpawnerGUI(plugin);
    }

    @EventHandler
    public void onSpawnerPlace(BlockPlaceEvent event) {
        if (event.getBlockPlaced().getType() != Material.SPAWNER) {
            return;
        }

        Block block = event.getBlockPlaced();
        if (!(block.getState() instanceof CreatureSpawner)) {
            return;
        }

        CreatureSpawner placedSpawner = (CreatureSpawner) block.getState();
        Block blockAgainst = event.getBlockAgainst();
        ItemStack itemInHand = event.getItemInHand();

        // Determine the EntityType from the item in hand's PDC first
        EntityType placedSpawnerType = spawnerManager.getSpawnerTypeFromItem(itemInHand);
        if (placedSpawnerType == null) {
            // If item has no type in PDC, try to get it from the spawner block itself
            placedSpawnerType = placedSpawner.getSpawnedType();
            if (placedSpawnerType == null) {
                // Fallback to configured default if still null
                placedSpawnerType = spawnerManager.getDefaultSpawnerType();
            }
        }
        // Always set the spawner's type and update
        placedSpawner.setSpawnedType(placedSpawnerType);
        placedSpawner.update();

        // Initialize metadata for the placed spawner
        spawnerManager.setStackSize(placedSpawner, 1);
        placedSpawner.getPersistentDataContainer().set(spawnerManager.getSpawnerTypeKey(), PersistentDataType.STRING, placedSpawnerType.name());
        placedSpawner.update();
        spawnerManager.spawnStackDisplayArmorStand(placedSpawner); // Spawn display on place


        if (blockAgainst.getType() == Material.SPAWNER) {
            CreatureSpawner existingSpawner = (CreatureSpawner) blockAgainst.getState();

            // Ensure existing spawner has metadata and correct type
            EntityType existingSpawnerType = spawnerManager.getSpawnerTypeFromBlock(existingSpawner); // Read from block's PDC
            if (existingSpawnerType == null) { // Fallback if block's PDC is missing
                existingSpawnerType = existingSpawner.getSpawnedType();
                if (existingSpawnerType == null) existingSpawnerType = spawnerManager.getDefaultSpawnerType();
                existingSpawner.getPersistentDataContainer().set(spawnerManager.getSpawnerTypeKey(), PersistentDataType.STRING, existingSpawnerType.name());
                existingSpawner.update();
            }
            if (!existingSpawner.getPersistentDataContainer().has(spawnerManager.getSpawnerStackKey(), PersistentDataType.INTEGER)) {
                spawnerManager.setStackSize(existingSpawner, 1);
            }


            if (existingSpawnerType == placedSpawnerType) { // Compare types
                spawnerManager.incrementStackSize(existingSpawner, 1);
                event.getPlayer().sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("spawner-inventory-listener-messages.add-success", "&aAdded %amount% spawners. New stack: %new_stack%"))
                        .replace("%amount%", "1")
                        .replace("%new_stack%", String.valueOf(spawnerManager.getStackSize(existingSpawner))));

                if (event.getPlayer().getGameMode() != GameMode.CREATIVE) {
                    event.getItemInHand().setAmount(event.getItemInHand().getAmount() - 1);
                }
                event.setCancelled(true);
            }
        } else {
            // If it's a new spawner being placed, ensure its name is updated
            spawnerManager.updateStackDisplayArmorStand(placedSpawner);
        }
    }

    @EventHandler
    public void onSpawnerBreak(BlockBreakEvent event) {
        if (event.getBlock().getType() != Material.SPAWNER) {
            return;
        }

        if (!(event.getBlock().getState() instanceof CreatureSpawner)) {
            return;
        }

        CreatureSpawner spawner = (CreatureSpawner) event.getBlock().getState();
        int stackSize = spawnerManager.getStackSize(spawner);

        if (stackSize > 1) {
            spawnerManager.setStackSize(spawner, stackSize - 1);
            event.getPlayer().sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("spawner-inventory-listener-messages.remove-success", "&aRemoved %amount% spawners. New stack: %new_stack%"))
                    .replace("%amount%", "1")
                    .replace("%new_stack%", String.valueOf(stackSize - 1)));

            if (event.getPlayer().getGameMode() != GameMode.CREATIVE) {
                EntityType spawnerType = spawnerManager.getSpawnerTypeFromBlock(spawner); // Use type from block's PDC
                if (spawnerType == null) spawnerType = spawnerManager.getDefaultSpawnerType(); // Fallback
                event.getBlock().getWorld().dropItemNaturally(event.getBlock().getLocation(), spawnerManager.createSpawnerItemStack(spawnerType, 1));
            }
            event.setCancelled(true);
        } else {
            spawnerManager.removeStackDisplayArmorStand(spawner); // Remove display when last spawner breaks
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getClickedBlock() == null || event.getClickedBlock().getType() != Material.SPAWNER) return;

        Player player = event.getPlayer();
        Block clickedBlock = event.getClickedBlock();
        ItemStack itemInHand = player.getInventory().getItemInMainHand();
        Material fuelMaterial = Material.valueOf(spawnerManager.getUpgradeConfig().getString("fuel.item", "COAL_BLOCK"));

        if (clickedBlock.getState() instanceof CreatureSpawner) {
            CreatureSpawner spawner = (CreatureSpawner) clickedBlock.getState();

            // Handle fueling the spawner
            if (itemInHand != null && itemInHand.getType() == fuelMaterial) {
                event.setCancelled(true);
                int amount = itemInHand.getAmount();
                long durationPerItem = spawnerManager.getUpgradeConfig().getLong("fuel.duration-per-item-seconds", 3600);
                spawnerManager.addFuelTime(spawner, durationPerItem * amount);
                
                if(player.getGameMode() != GameMode.CREATIVE) {
                    itemInHand.setAmount(0);
                }
                
                player.sendMessage(ChatColor.GREEN + "Added " + amount + " fuel. New duration: " + spawnerManager.getFuelTime(spawner) + "s");
                return;
            }

            // If player is sneaking, bypass GUI and let them place/break normally
            if (player.isSneaking()) {
                return;
            }

            // Ensure spawner has metadata and correct type before opening GUI
            EntityType spawnerType = spawnerManager.getSpawnerTypeFromBlock(spawner);
            if (spawnerType == null) {
                spawnerType = spawner.getSpawnedType();
                if (spawnerType == null) spawnerType = spawnerManager.getDefaultSpawnerType();
                spawner.getPersistentDataContainer().set(spawnerManager.getSpawnerTypeKey(), PersistentDataType.STRING, spawnerType.name());
                spawner.update();
            }
            if (!spawner.getPersistentDataContainer().has(spawnerManager.getSpawnerStackKey(), PersistentDataType.INTEGER)) {
                spawnerManager.setStackSize(spawner, 1);
            }
            spawnerManager.updateStackDisplayArmorStand(spawner);

            spawnerGUI.openSpawnerGUI(player, spawner);
            event.setCancelled(true); // Prevent opening default spawner GUI
        }
    }
}
