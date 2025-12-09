package com.hadesdc.hadesGens.mobcoins.shop;

import com.hadesdc.hadesGens.HadesGens;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public class MobcoinShopGUI {

    private final HadesGens plugin;
    private final MobcoinShopManager shopManager;

    public MobcoinShopGUI(HadesGens plugin) {
        this.plugin = plugin;
        this.shopManager = plugin.getMobcoinShopManager();
    }

    public void openShopPage(Player player, String pageId) {
        ShopGUI shopPage = shopManager.getShopPage(pageId);
        if (shopPage == null) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-shop-listener-messages.shop-page-not-found", "&cShop page not found: %page_id%"))
                    .replace("%page_id%", pageId));
            return;
        }
        Inventory gui = shopPage.build();
        player.openInventory(gui);
    }
}
