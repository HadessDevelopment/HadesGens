package com.hadesdc.hadesGens.mobcoins.shop;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.mobcoins.MobcoinManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class MobcoinShopListener implements Listener {

    private final HadesGens plugin;
    private final MobcoinManager mobcoinManager;
    private final MobcoinShopManager shopManager;
    private final MobcoinEnchantGUI enchantGUI;
    private final MobcoinUpgradeGUI upgradeGUI;

    public MobcoinShopListener(HadesGens plugin) {
        this.plugin = plugin;
        this.mobcoinManager = plugin.getMobcoinManager();
        this.shopManager = plugin.getMobcoinShopManager();
        this.enchantGUI = new MobcoinEnchantGUI(plugin);
        this.upgradeGUI = new MobcoinUpgradeGUI(plugin);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        ShopGUI currentPage = null;
        for (ShopGUI page : shopManager.getShopPages().values()) {
            if (event.getView().getTitle().equals(page.getTitle())) {
                currentPage = page;
                break;
            }
        }

        if (currentPage == null) {
            return;
        }

        event.setCancelled(true);

        ItemStack clickedItem = event.getCurrentItem();
        if (clickedItem == null || clickedItem.isSimilar(currentPage.getFillerItem())) {
            return;
        }

        Player player = (Player) event.getWhoClicked();
        ShopItem shopItem = currentPage.getItems().get(event.getSlot());

        if (shopItem != null) {
            String action = shopItem.getAction();
            String[] actionParts = action.split(":", 2);
            String actionType = actionParts[0];
            String actionValue = actionParts.length > 1 ? actionParts[1] : "";

            switch (actionType) {
                case "open_page":
                    plugin.getMobcoinShopGUI().openShopPage(player, actionValue);
                    break;
                case "open_enchant_menu":
                    enchantGUI.openEnchantGUI(player);
                    break;
                case "open_upgrade_menu":
                    upgradeGUI.openUpgradeGUI(player);
                    break;
                case "buy":
                    if (mobcoinManager.takeMobcoins(player.getUniqueId(), shopItem.getCost())) {
                        player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getConfig().getString("mobcoin-shop-listener-messages.purchase-success", "&aYou purchased the %item_name%!"))
                                .replace("%item_name%", shopItem.getDisplayItem().getItemMeta().getDisplayName()));
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), actionValue.replace("%player%", player.getName()));
                        player.closeInventory();
                    } else {
                        player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getConfig().getString("mobcoin-shop-listener-messages.not-enough-mobcoins", "&cYou don't have enough mobcoins for that!")));
                    }
                    break;
                default:
                    player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getConfig().getString("mobcoin-shop-listener-messages.unknown-shop-action", "&cUnknown shop action: %action_type%"))
                            .replace("%action_type%", actionType));
                    break;
            }
        }
    }
}
