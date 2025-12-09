package com.hadesdc.hadesGens.gui;

import com.hadesdc.hadesGens.HadesGens;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.stream.Collectors;

public class GUIItemManager {

    private final HadesGens plugin;

    public GUIItemManager(HadesGens plugin) {
        this.plugin = plugin;
    }

    public ItemStack createGuiItem(String path) {
        ConfigurationSection section = plugin.getGeneralSettings().getConfigurationSection(path);
        if (section == null) {
            plugin.getLogger().warning("Missing configuration section for GUI item: " + path);
            return new ItemStack(Material.BARRIER);
        }

        Material material = Material.matchMaterial(section.getString("material", "STONE"));
        if (material == null) {
            plugin.getLogger().warning("Invalid material for GUI item at " + path + ". Using STONE.");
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
