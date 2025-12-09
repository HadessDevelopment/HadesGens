package com.hadesdc.hadesGens.listeners;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.playershops.PlayerShop;
import com.hadesdc.hadesGens.playershops.PlayerShopGUI;
import com.hadesdc.hadesGens.playershops.PlayerShopManager;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PlayerShopGUIListener implements Listener {

    private final HadesGens plugin;
    private final PlayerShopManager shopManager;
    private final Economy economy;
    private final Map<UUID, ShopUpdateState> updateStates = new HashMap<>();

    public PlayerShopGUIListener(HadesGens plugin) {
        this.plugin = plugin;
        this.shopManager = plugin.getPlayerShopManager();
        this.economy = HadesGens.getEconomy();
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        String guiTitle = ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("gui-titles.player-shop-management-gui", "&8Manage Your Shop"));
        if (!event.getView().getTitle().equals(guiTitle)) {
            return;
        }

        event.setCancelled(true);

        Player player = (Player) event.getWhoClicked();
        ItemStack clickedItem = event.getCurrentItem();

        if (clickedItem == null || clickedItem.getType() == Material.AIR) {
            return;
        }

        PlayerShop shop = PlayerShopGUI.getShopFromGUI(event.getInventory());
        if (shop == null) {
            return;
        }

        switch (clickedItem.getType()) {
            case DIAMOND: // Withdraw Earnings
                double earnings = shop.getEarnings();
                if (earnings > 0) {
                    economy.depositPlayer(player, earnings);
                    shop.setEarnings(0);
                    player.sendMessage(ChatColor.GREEN + "You have withdrawn $" + String.format("%.2f", earnings) + " from your shop.");
                    plugin.getPlayerShopGUI().openShopManagementGUI(player, shop); // Refresh GUI
                } else {
                    player.sendMessage(ChatColor.RED + "You have no earnings to withdraw.");
                }
                break;
            case BARRIER: // Remove Shop
                shopManager.removeShop(shop.getChestLocation());
                player.sendMessage(ChatColor.GREEN + "Your shop has been removed.");
                player.closeInventory();
                break;
            case CHEST: // Change Item
                player.closeInventory();
                player.sendMessage(ChatColor.GREEN + "Please hold the new item you want to sell and type 'set'.");
                updateStates.put(player.getUniqueId(), new ShopUpdateState(shop, ShopUpdateState.UpdateAction.SET_ITEM));
                break;
            case GOLD_INGOT: // Change Price
                player.closeInventory();
                player.sendMessage(ChatColor.GREEN + "Please type the new price for your item in chat.");
                updateStates.put(player.getUniqueId(), new ShopUpdateState(shop, ShopUpdateState.UpdateAction.SET_PRICE));
                break;
            case IRON_INGOT: // Change Quantity
                player.closeInventory();
                player.sendMessage(ChatColor.GREEN + "Please type the new quantity for your item in chat.");
                updateStates.put(player.getUniqueId(), new ShopUpdateState(shop, ShopUpdateState.UpdateAction.SET_QUANTITY));
                break;
            default:
                break;
        }
    }

    public Map<UUID, ShopUpdateState> getUpdateStates() {
        return updateStates;
    }

    public static class ShopUpdateState {
        public enum UpdateAction { SET_ITEM, SET_PRICE, SET_QUANTITY }
        public PlayerShop shop;
        public UpdateAction action;

        public ShopUpdateState(PlayerShop shop, UpdateAction action) {
            this.shop = shop;
            this.action = action;
        }
    }
}
