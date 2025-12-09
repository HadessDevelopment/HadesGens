package com.hadesdc.hadesGens.listeners;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.gens.Gen;
import com.hadesdc.hadesGens.gens.GenManager;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class GenListener implements Listener {

    private final HadesGens plugin;
    private final GenManager genManager;
    private final Economy econ;

    public GenListener(HadesGens plugin) {
        this.plugin = plugin;
        this.genManager = plugin.getGenManager();
        this.econ = HadesGens.getEconomy();
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        String guiTitle = ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("gui-titles.generator-shop", "Generator Shop"));

        // Check if the inventory is the Generator Shop
        if (!event.getView().getTitle().equals(guiTitle)) {
            return;
        }

        // Prevent players from taking items from the GUI
        event.setCancelled(true);

        // Ensure the click is inside the inventory and on an item
        if (event.getCurrentItem() == null || !event.getCurrentItem().hasItemMeta()) {
            return;
        }

        Player player = (Player) event.getWhoClicked();
        ItemStack clickedItem = event.getCurrentItem();
        String itemName = ChatColor.stripColor(clickedItem.getItemMeta().getDisplayName());

        // Find the generator that was clicked
        Gen clickedGen = genManager.getGenByName(itemName);
        if (clickedGen == null) {
            return; // Should not happen if GUI is set up correctly
        }

        double cost = clickedGen.getCost();

        // Check if the player can afford the generator
        if (econ.has(player, cost)) {
            // Attempt to withdraw money
            EconomyResponse response = econ.withdrawPlayer(player, cost);
            if (response.transactionSuccess()) {
                // Add the generator to the player
                genManager.addGen(player.getUniqueId(), clickedGen, 1);
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("gen-listener-messages.purchase-success", "&aYou purchased a %gen_name%!"))
                        .replace("%gen_name%", clickedGen.getName()));
                // Refresh the GUI to show the updated count
                plugin.getGenGUI().openGenGUI(player);
            } else {
                // This can happen if another plugin cancels the transaction
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("gen-listener-messages.transaction-error", "&cAn error occurred during the transaction: %error_message%"))
                        .replace("%error_message%", response.errorMessage));
            }
        } else {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("gen-listener-messages.cannot-afford", "&cYou cannot afford this generator!")));
        }
    }
}
