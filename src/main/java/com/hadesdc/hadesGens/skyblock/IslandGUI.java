package com.hadesdc.hadesGens.skyblock;

import com.hadesdc.hadesGens.HadesGens;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.stream.Collectors;

public class IslandGUI {

    private final HadesGens plugin;
    private final IslandManager islandManager;

    public IslandGUI(HadesGens plugin) {
        this.plugin = plugin;
        this.islandManager = plugin.getIslandManager();
    }

    public void openIslandGUI(Player player) {
        if (plugin.isDebugMode()) {
            plugin.getLogger().info("DEBUG: Attempting to open IslandGUI for " + player.getName());
        }

        String guiTitle = ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("gui-titles.island-gui", "&8Your Island"));
        Inventory gui = Bukkit.createInventory(null, 27, guiTitle);

        Island island = islandManager.getIsland(player.getUniqueId());

        if (island == null) {
            // Player does not have an island, show the create button
            gui.setItem(13, createGuiItem("island-gui-items.create-island"));
        } else {
            // Player has an island, show the management buttons
            gui.setItem(11, createGuiItem("island-gui-items.teleport-home"));
            gui.setItem(13, createGuiItem("island-gui-items.island-members"));
            gui.setItem(15, createGuiItem("island-gui-items.island-settings"));
        }

        player.openInventory(gui);
        if (plugin.isDebugMode()) {
            plugin.getLogger().info("DEBUG: IslandGUI opened for " + player.getName());
        }
    }

    private ItemStack createGuiItem(String path) {
        ConfigurationSection section = plugin.getGeneralSettings().getConfigurationSection(path);
        if (section == null) {
            plugin.getLogger().warning("Missing configuration section for IslandGUI item: " + path);
            return new ItemStack(Material.BARRIER); // Return a barrier as a fallback
        }

        Material material = Material.matchMaterial(section.getString("material", "STONE"));
        if (material == null) {
            plugin.getLogger().warning("Invalid material for IslandGUI item at " + path + ". Using STONE.");
            material = Material.STONE;
        }

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        String displayName = ChatColor.translateAlternateColorCodes('&', section.getString("display-name", "Missing Name"));
        meta.setDisplayName(displayName);

        List<String> lore = section.getStringList("lore").stream()
                .map(line -> ChatColor.translateAlternateColorCodes('&', line))
                .collect(Collectors.toList());
        meta.setLore(lore);

        item.setItemMeta(meta);
        return item;
    }
}
