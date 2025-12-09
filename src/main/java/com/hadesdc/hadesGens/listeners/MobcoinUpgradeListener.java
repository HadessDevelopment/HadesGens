package com.hadesdc.hadesGens.listeners;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.items.CustomItemManager;
import com.hadesdc.hadesGens.mobcoins.MobcoinManager;
import com.hadesdc.hadesGens.mobcoins.shop.MobcoinUpgradeGUI;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public class MobcoinUpgradeListener implements Listener {

    private final HadesGens plugin;
    private final MobcoinManager mobcoinManager;
    private final CustomItemManager customItemManager;

    public MobcoinUpgradeListener(HadesGens plugin) {
        this.plugin = plugin;
        this.mobcoinManager = plugin.getMobcoinManager();
        this.customItemManager = plugin.getCustomItemManager();
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        Player player = MobcoinUpgradeGUI.getPlayerFromGUI(event.getInventory());
        if (player == null) {
            return; // Not an upgrade GUI
        }

        event.setCancelled(true);

        ItemStack clickedItem = event.getCurrentItem();
        if (clickedItem == null) return;

        if (clickedItem.getType() == Material.ARROW) {
            plugin.getMobcoinShopGUI().openShopPage(player, "upgrades"); // Assuming "upgrades" is the page for upgrade options
            return;
        }

        if (clickedItem.getType() == Material.ANVIL) {
            ItemStack itemToUpgrade = player.getInventory().getItemInMainHand();
            if (itemToUpgrade == null || !itemToUpgrade.hasItemMeta()) {
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-upgrade-listener-messages.not-holding-item", "&cYou are no longer holding the item to upgrade!")));
                player.closeInventory();
                return;
            }

            ItemMeta meta = itemToUpgrade.getItemMeta();
            String itemId = meta.getPersistentDataContainer().get(customItemManager.customItemIdKey, PersistentDataType.STRING);
            int currentTier = meta.getPersistentDataContainer().get(customItemManager.itemTierKey, PersistentDataType.INTEGER);
            double upgradeCost = customItemManager.getUpgradeCost(currentTier + 1);

            if (mobcoinManager.takeMobcoins(player.getUniqueId(), upgradeCost)) {
                ItemStack upgradedItem = customItemManager.createTieredItem(itemId, currentTier + 1);
                player.getInventory().setItemInMainHand(upgradedItem);
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-upgrade-listener-messages.purchase-success", "&aYour item has been upgraded to Tier %tier%!"))
                        .replace("%tier%", customItemManager.toRoman(currentTier + 1)));
                player.closeInventory();
            } else {
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-upgrade-listener-messages.not-enough-mobcoins", "&cYou don't have enough mobcoins for that!")));
            }
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        MobcoinUpgradeGUI.removeUpgradeGUI(event.getInventory());
    }
}
