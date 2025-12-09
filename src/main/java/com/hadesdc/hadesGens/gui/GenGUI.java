package com.hadesdc.hadesGens.gui;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.gens.Gen;
import com.hadesdc.hadesGens.gens.GenManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class GenGUI {

    private final HadesGens plugin;
    private final GenManager genManager;

    public GenGUI(HadesGens plugin) {
        this.plugin = plugin;
        this.genManager = plugin.getGenManager();
    }

    public void openGenGUI(Player player) {
        String guiTitle = ChatColor.translateAlternateColorCodes('&', plugin.getConfig().getString("gui-titles.generator-shop", "&8Generator Shop"));

        // Calculate inventory size: at least 9, and a multiple of 9
        int numGens = genManager.getAvailableGens().size();
        int rows = (int) Math.ceil(numGens / 9.0);
        int size = Math.max(9, rows * 9);

        Inventory gui = Bukkit.createInventory(null, size, guiTitle);

        for (Gen gen : genManager.getAvailableGens()) {
            ItemStack item = new ItemStack(gen.getMaterial());
            ItemMeta meta = item.getItemMeta();

            int owned = genManager.getPlayerGenCount(player.getUniqueId(), gen);

            meta.setDisplayName(ChatColor.GREEN + gen.getName());
            List<String> lore = new ArrayList<>();
            lore.add(ChatColor.GRAY + "Cost: " + ChatColor.GOLD + String.format("%,.2f", gen.getCost())); // Format cost
            lore.add(ChatColor.GRAY + "Generates: " + ChatColor.YELLOW + gen.getProductionRate() + "/s");
            lore.add("");
            lore.add(ChatColor.GRAY + "You own: " + ChatColor.AQUA + owned);
            lore.add("");
            lore.add(ChatColor.YELLOW + "Click to buy!");

            meta.setLore(lore);
            item.setItemMeta(meta);
            gui.addItem(item);
        }

        player.openInventory(gui);
    }
}
