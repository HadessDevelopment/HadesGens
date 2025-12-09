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

public class IslandSettingsGUI {

    private final HadesGens plugin;

    public IslandSettingsGUI(HadesGens plugin) {
        this.plugin = plugin;
    }

    public void openSettingsGUI(Player player, Island island) {
        String guiTitle = ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("gui-titles.island-settings-gui", "&8Island Settings"));
        Inventory gui = Bukkit.createInventory(null, 27, guiTitle);

        // Permission toggles
        int slot = 10;
        for (IslandPermission perm : IslandPermission.values()) {
            boolean enabled = island.getMemberPermissions().getOrDefault(perm, false);
            Material material = enabled ? Material.LIME_WOOL : Material.RED_WOOL;
            ChatColor color = enabled ? ChatColor.GREEN : ChatColor.RED;
            String status = enabled ? "Enabled" : "Disabled";

            ItemStack permItem = new ItemStack(material);
            ItemMeta permMeta = permItem.getItemMeta();
            if (permMeta == null) continue; // Defensive check

            permMeta.setDisplayName(color + perm.getDisplayName());
            
            List<String> lore = plugin.getGeneralSettings().getStringList("island-settings-gui-items.permission-item.lore").stream()
                    .map(line -> ChatColor.translateAlternateColorCodes('&', line)
                            .replace("%description%", perm.getDescription())
                            .replace("%status%", status))
                    .collect(Collectors.toList());
            permMeta.setLore(lore);
            
            permItem.setItemMeta(permMeta);
            gui.setItem(slot++, permItem);
        }

        // Back button
        gui.setItem(18, createGuiItem("island-settings-gui-items.back-button")); // Bottom-left corner

        player.openInventory(gui);
    }

    private ItemStack createGuiItem(String path) {
        ConfigurationSection section = plugin.getGeneralSettings().getConfigurationSection(path);
        if (section == null) {
            plugin.getLogger().warning("Missing configuration section for IslandSettingsGUI item: " + path);
            return new ItemStack(Material.BARRIER); // Return a barrier as a fallback
        }

        Material material = Material.matchMaterial(section.getString("material", "STONE"));
        if (material == null) {
            plugin.getLogger().warning("Invalid material for IslandSettingsGUI item at " + path + ". Using STONE.");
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
