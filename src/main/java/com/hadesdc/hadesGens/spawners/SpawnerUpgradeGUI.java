package com.hadesdc.hadesGens.spawners;

import com.hadesdc.hadesGens.HadesGens;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class SpawnerUpgradeGUI {

    private final HadesGens plugin;
    private final SpawnerManager spawnerManager;
    private static final Map<Inventory, CreatureSpawner> openUpgradeGUIs = new HashMap<>();

    public SpawnerUpgradeGUI(HadesGens plugin) {
        this.plugin = plugin;
        this.spawnerManager = plugin.getSpawnerManager();
    }

    public void openUpgradeGUI(Player player, CreatureSpawner spawner) {
        String guiTitle = ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("gui-titles.spawner-upgrade-gui", "&8Spawner Upgrades"));
        Inventory gui = Bukkit.createInventory(null, 27, guiTitle);

        // Speed Upgrade Item
        gui.setItem(10, createUpgradeItem(spawner, "SPEED"));

        // Efficiency Upgrade Item
        gui.setItem(12, createUpgradeItem(spawner, "EFFICIENCY"));

        // Empowered Upgrade Item
        gui.setItem(14, createUpgradeItem(spawner, "EMPOWERED"));

        // Daylight Hunter Upgrade Item
        gui.setItem(16, createUpgradeItem(spawner, "DAYLIGHT_HUNTER"));
        
        // Chunk Loader Upgrade Item
        gui.setItem(22, createUpgradeItem(spawner, "CHUNK_LOADER")); // Centered at the bottom

        // Back Button
        gui.setItem(18, createBackButton()); // Bottom left

        player.openInventory(gui);
        openUpgradeGUIs.put(gui, spawner); // Track the GUI
    }

    private ItemStack createUpgradeItem(CreatureSpawner spawner, String upgradeType) {
        ConfigurationSection upgradeSection = spawnerManager.getUpgradeConfig().getConfigurationSection("upgrades." + upgradeType);
        if (upgradeSection == null) {
            return new ItemStack(Material.BARRIER);
        }

        Material material = Material.matchMaterial(upgradeSection.getString("gui.material", "STONE"));
        ItemStack item = new ItemStack(material != null ? material : Material.STONE);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        int currentLevel = spawnerManager.getUpgradeLevel(spawner, upgradeType);
        int maxLevel = upgradeSection.getInt("max-level", 1);
        double cost = spawnerManager.getUpgradeCost(upgradeType, currentLevel + 1);
        double effect = spawnerManager.getUpgradeValue(upgradeType, currentLevel);

        meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', upgradeSection.getString("gui.name")));

        List<String> lore = upgradeSection.getStringList("gui.lore").stream()
                .map(line -> {
                    String processedLine = line
                            .replace("%current_level%", String.valueOf(currentLevel))
                            .replace("%max_level%", String.valueOf(maxLevel))
                            .replace("%cost%", cost != -1 ? String.valueOf(cost) : "Maxed Out")
                            .replace("%effect%", String.format("%.0f", effect * 100)) // Corrected format specifier
                            .replace("%status%", currentLevel > 0 ? "&aActive" : "&cInactive");
                    return ChatColor.translateAlternateColorCodes('&', processedLine);
                })
                .collect(Collectors.toList());

        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createBackButton() {
        ConfigurationSection backButtonSection = spawnerManager.getUpgradeConfig().getConfigurationSection("gui.back-button");
        if (backButtonSection == null) {
            return new ItemStack(Material.ARROW);
        }
        Material material = Material.matchMaterial(backButtonSection.getString("material", "ARROW"));
        ItemStack item = new ItemStack(material != null ? material : Material.ARROW);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', backButtonSection.getString("name")));
        List<String> lore = backButtonSection.getStringList("lore").stream()
                .map(line -> ChatColor.translateAlternateColorCodes('&', line))
                .collect(Collectors.toList());
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    public static CreatureSpawner getSpawnerFromUpgradeGUI(Inventory gui) {
        return openUpgradeGUIs.get(gui);
    }

    public static void removeUpgradeGUI(Inventory gui) {
        openUpgradeGUIs.remove(gui);
    }
}
