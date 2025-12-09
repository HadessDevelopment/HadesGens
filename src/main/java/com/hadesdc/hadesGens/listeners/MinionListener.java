package com.hadesdc.hadesGens.listeners;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.minions.Minion;
import com.hadesdc.hadesGens.minions.MinionManager;
import com.hadesdc.hadesGens.minions.MinionType;
import com.hadesdc.hadesGens.minions.MinionGUI;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public class MinionListener implements Listener {

    private final HadesGens plugin;
    private final MinionManager minionManager;
    private final NamespacedKey minionTypeIdKey;
    private final MinionGUI minionGUI;

    public MinionListener(HadesGens plugin) {
        this.plugin = plugin;
        this.minionManager = plugin.getMinionManager();
        this.minionTypeIdKey = new NamespacedKey(plugin, "minion_type_id");
        this.minionGUI = new MinionGUI(plugin); // Pass plugin instance
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();

        if (event.getAction() != Action.RIGHT_CLICK_BLOCK && event.getAction() != Action.RIGHT_CLICK_AIR) {
            return;
        }
        if (item == null || item.getType() == Material.AIR) {
            return;
        }

        if (item.getType() != Material.ARMOR_STAND || !item.hasItemMeta()) {
            if (plugin.isDebugMode()) player.sendMessage(ChatColor.GRAY + "[MinionDebug] Interact: Not an Armor Stand item or no meta. Type: " + item.getType());
            return;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null || !meta.getPersistentDataContainer().has(minionTypeIdKey, PersistentDataType.STRING)) {
            if (plugin.isDebugMode()) {
                player.sendMessage(ChatColor.GRAY + "[MinionDebug] Interact: ItemMeta does not contain minion type ID. DisplayName: " + (meta != null ? meta.getDisplayName() : "N/A"));
                if (meta != null) player.sendMessage(ChatColor.GRAY + "[MinionDebug] Interact: Keys in PDC: " + meta.getPersistentDataContainer().getKeys());
            }
            return;
        }

        event.setCancelled(true);

        if (!minionManager.isMinionsEnabled()) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-listener-messages.minion-system-disabled", "&cThe minion system is currently disabled.")));
            return;
        }

        String minionId = meta.getPersistentDataContainer().get(minionTypeIdKey, PersistentDataType.STRING);
        MinionType type = minionManager.getMinionType(minionId);

        if (type != null) {
            Location placementLoc;
            if (event.getAction() == Action.RIGHT_CLICK_BLOCK && event.getClickedBlock() != null) {
                placementLoc = event.getClickedBlock().getLocation().add(0, 1, 0);
            } else {
                placementLoc = player.getLocation().add(player.getLocation().getDirection().multiply(2));
                placementLoc.setY(player.getLocation().getY());
            }

            Minion minion = minionManager.createMinionObject(player.getUniqueId(), type, placementLoc);
            minionManager.spawnMinionEntity(minion);
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-listener-messages.minion-placed", "&aYou have placed a %type% minion!"))
                    .replace("%type%", type.getDisplayName()));
            if (plugin.isDebugMode()) {
                player.sendMessage(ChatColor.GRAY + "[MinionDebug] Placed minion: " + type.getId() + " at " + minion.getLocation().toVector());
            }

            if (player.getGameMode() != GameMode.CREATIVE) {
                item.setAmount(item.getAmount() - 1);
            }
        } else {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-listener-messages.invalid-minion-type", "&cThat is not a valid minion type.")));
            if (plugin.isDebugMode()) {
                player.sendMessage(ChatColor.GRAY + "[MinionDebug] Failed to place minion: Invalid type ID " + minionId);
            }
        }
    }

    @EventHandler
    public void onMinionInteract(PlayerInteractAtEntityEvent event) {
        if (!minionManager.isMinionsEnabled()) {
            event.getPlayer().sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-listener-messages.minion-system-disabled", "&cThe minion system is currently disabled.")));
            event.setCancelled(true);
            return;
        }

        if (!(event.getRightClicked() instanceof ArmorStand)) return;

        Player player = event.getPlayer();
        ArmorStand armorStand = (ArmorStand) event.getRightClicked();
        Minion minion = minionManager.getMinionFromEntity(armorStand);

        if (minion == null) return; // Not a tracked minion

        // Check if player is owner
        if (!minion.getOwner().equals(player.getUniqueId())) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-listener-messages.not-your-minion", "&cThis is not your minion.")));
            event.setCancelled(true);
            return;
        }

        event.setCancelled(true);

        // Shift-clicking picks up the minion
        if (player.isSneaking()) {
            for (ItemStack invItem : minion.getMinionInventory().getContents()) { // Use getMinionInventory()
                if (invItem != null) {
                    player.getInventory().addItem(invItem);
                }
            }
            // Clear inventory
            minion.getMinionInventory().clear(); // Use clear() method

            minionManager.removeMinion(minion);
            if (minion.getType() != null) {
                player.getInventory().addItem(minionManager.createMinionItem(minion.getType()));
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-listener-messages.minion-broken", "&eYou have picked up your %type% minion."))
                        .replace("%type%", minion.getType().getDisplayName()));
                if (plugin.isDebugMode()) {
                    player.sendMessage(ChatColor.GRAY + "[MinionDebug] Picked up minion: " + minion.getTypeId());
                }
            } else {
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-listener-messages.error-pickup", "&cError picking up minion: type not found.")));
                if (plugin.isDebugMode()) {
                    player.sendMessage(ChatColor.GRAY + "[MinionDebug] Failed to pick up minion: Type not found for " + minion.getTypeId());
                }
            }
            return;
        }

        // Right-clicking with a chest links it
        ItemStack itemInHand = player.getInventory().getItemInMainHand();
        if (itemInHand.getType() == Material.CHEST) {
            if (player.getTargetBlock(null, 5) != null && player.getTargetBlock(null, 5).getType() == Material.CHEST) {
                minion.setLinkedChest(player.getTargetBlock(null, 5).getLocation());
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-listener-messages.minion-linked-chest", "&aMinion linked to chest at %location%."))
                        .replace("%location%", minion.getLinkedChest().getBlockX() + "," + minion.getLinkedChest().getBlockY() + "," + minion.getLinkedChest().getBlockZ()));
                if (plugin.isDebugMode()) {
                    player.sendMessage(ChatColor.GRAY + "[MinionDebug] Minion " + minion.getTypeId() + " linked to chest at " + minion.getLinkedChest().toVector());
                }
            } else {
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-listener-messages.minion-no-chest-found", "&cNo chest found at this location.")));
            }
        } else {
            // Open minion inventory GUI
            minionGUI.openMinionInventory(player, minion);
            if (plugin.isDebugMode()) {
                player.sendMessage(ChatColor.GRAY + "[MinionDebug] Opened inventory for minion: " + minion.getTypeId());
            }
        }
    }
}
