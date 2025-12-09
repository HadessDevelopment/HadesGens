package com.hadesdc.hadesGens.minions;

import com.hadesdc.hadesGens.HadesGens;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class MinionGUI {

    private final HadesGens plugin;

    // Map to keep track of which inventory belongs to which minion
    private static final Map<Inventory, Minion> openMinionInventories = new HashMap<>();
    private static final Map<Minion, Inventory> minionToOpenInventory = new HashMap<>(); // New map for reverse lookup

    public MinionGUI(HadesGens plugin) {
        this.plugin = plugin;
    }

    public void openMinionInventory(Player player, Minion minion) {
        MinionType type = minion.getType();
        if (type == null) {
            player.sendMessage(ChatColor.RED + "Error: Minion type not found.");
            return;
        }

        int guiRows = plugin.getGeneralSettings().getInt("minions.gui-rows", 5);
        if (guiRows < 1 || guiRows > 6) {
            plugin.getLogger().warning("Minion GUI rows must be between 1 and 6. Defaulting to 5.");
            guiRows = 5;
        }
        int guiSize = guiRows * 9;

        String guiTitle = ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("gui-titles.minion-inventory-gui", "%minion_display_name% Inventory"))
                .replace("%minion_display_name%", type.getDisplayName());

        Inventory minionInvGUI = Bukkit.createInventory(null, guiSize, guiTitle);

        // Create filler item from config
        ItemStack filler = createGuiItem("minion-gui-items.filler-item");

        // Fill all slots with filler
        for (int i = 0; i < guiSize; i++) {
            minionInvGUI.setItem(i, filler);
        }

        // Place minion's actual inventory into the designated slots
        List<Integer> minionInventorySlots = plugin.getGeneralSettings().getIntegerList("minions.minion-inventory-slots");
        ItemStack[] minionContents = minion.getMinionInventory().getContents(); // Get contents from the Minion's Inventory object
        for (int i = 0; i < minionContents.length && i < minionInventorySlots.size(); i++) {
            minionInvGUI.setItem(minionInventorySlots.get(i), minionContents[i]);
        }
        
        openMinionInventories.put(minionInvGUI, minion);
        minionToOpenInventory.put(minion, minionInvGUI); // Store reverse mapping
        player.openInventory(minionInvGUI);
    }

    public static Minion getMinionFromInventory(Inventory inventory) {
        return openMinionInventories.get(inventory);
    }

    public static void removeMinionInventory(Inventory inventory) {
        Minion minion = openMinionInventories.remove(inventory);
        if (minion != null) {
            minionToOpenInventory.remove(minion);
        }
    }

    // New method to update an open minion inventory GUI
    public static void updateMinionInventoryGUI(Minion minion) {
        Inventory gui = minionToOpenInventory.get(minion);
        if (gui != null) {
            List<Integer> minionInventorySlots = HadesGens.getPlugin(HadesGens.class).getGeneralSettings().getIntegerList("minions.minion-inventory-slots");
            ItemStack[] minionContents = minion.getMinionInventory().getContents(); // Get contents from the Minion's Inventory object
            for (int i = 0; i < minionContents.length && i < minionInventorySlots.size(); i++) {
                gui.setItem(minionInventorySlots.get(i), minionContents[i]);
            }
        }
    }

    private ItemStack createGuiItem(String path) {
        ConfigurationSection section = plugin.getGeneralSettings().getConfigurationSection(path);
        if (section == null) {
            plugin.getLogger().warning("Missing configuration section for MinionGUI item: " + path);
            return new ItemStack(Material.BARRIER); // Return a barrier as a fallback
        }

        Material material = Material.matchMaterial(section.getString("material", "STONE"));
        if (material == null) {
            plugin.getLogger().warning("Invalid material for MinionGUI item at " + path + ". Using STONE.");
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
