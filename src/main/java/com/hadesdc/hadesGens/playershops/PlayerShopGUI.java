package com.hadesdc.hadesGens.playershops;

import com.hadesdc.hadesGens.HadesGens;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.stream.Collectors;

public class PlayerShopGUI {

    private final HadesGens plugin;
    private final PlayerShopManager shopManager;
    private FileConfiguration guiConfig;
    private static final Map<Inventory, PlayerShop> openShopGUIs = new HashMap<>();

    public PlayerShopGUI(HadesGens plugin) {
        this.plugin = plugin;
        this.shopManager = plugin.getPlayerShopManager();
        loadGUIConfig();
    }

    private void loadGUIConfig() {
        File configFile = new File(plugin.getDataFolder(), "playershops/gui.yml");
        if (!configFile.exists()) {
            plugin.saveResource("playershops/gui.yml", false);
        }
        guiConfig = YamlConfiguration.loadConfiguration(configFile);
    }

    public void openShopManagementGUI(Player player, PlayerShop shop) {
        String guiTitle = ChatColor.translateAlternateColorCodes('&', guiConfig.getString("gui-titles.player-shop-management-gui", "&8Manage Your Shop"));
        Inventory gui = Bukkit.createInventory(null, 27, guiTitle);

        // Display item for sale
        ItemStack itemForSaleDisplay = shop.getItemForSale().clone();
        itemForSaleDisplay.setAmount(shop.getQuantity());
        ItemMeta itemMeta = itemForSaleDisplay.getItemMeta();
        if (itemMeta != null) {
            itemMeta.setDisplayName(ChatColor.YELLOW + "Item for Sale: " + shop.getItemDisplayName());
            itemMeta.setLore(Arrays.asList(
                    ChatColor.GRAY + "Price: " + ChatColor.GREEN + "$" + String.format("%.2f", shop.getPrice()),
                    ChatColor.GRAY + "Quantity: " + ChatColor.AQUA + shop.getQuantity()
            ));
            itemForSaleDisplay.setItemMeta(itemMeta);
        }
        gui.setItem(4, itemForSaleDisplay); // Top center

        // Change Item button
        gui.setItem(10, createGuiItem("player-shop-management-gui-items.change-item-button"));

        // Change Price button
        gui.setItem(12, createGuiItem("player-shop-management-gui-items.change-price-button"));

        // Change Quantity button
        gui.setItem(14, createGuiItem("player-shop-management-gui-items.change-quantity-button"));

        // Withdraw Earnings button
        ItemStack withdrawButton = createGuiItem("player-shop-management-gui-items.withdraw-earnings-button");
        ItemMeta withdrawMeta = withdrawButton.getItemMeta();
        if (withdrawMeta != null) {
            List<String> lore = guiConfig.getStringList("player-shop-management-gui-items.withdraw-earnings-button.lore").stream()
                    .map(line -> ChatColor.translateAlternateColorCodes('&', line)
                            .replace("%earnings%", String.format("%.2f", shop.getEarnings())))
                    .collect(Collectors.toList());
            withdrawMeta.setLore(lore);
            withdrawButton.setItemMeta(withdrawMeta);
        }
        gui.setItem(16, withdrawButton);

        // Remove Shop button
        gui.setItem(22, createGuiItem("player-shop-management-gui-items.remove-shop-button")); // Bottom center

        player.openInventory(gui);
        openShopGUIs.put(gui, shop);
    }

    public static PlayerShop getShopFromGUI(Inventory gui) {
        return openShopGUIs.get(gui);
    }

    public static void removeShopGUI(Inventory gui) {
        openShopGUIs.remove(gui);
    }

    private ItemStack createGuiItem(String path) {
        ConfigurationSection section = guiConfig.getConfigurationSection(path);
        if (section == null) {
            plugin.getLogger().log(Level.WARNING, "Missing configuration section for PlayerShopGUI item: " + path + " in playershops/gui.yml");
            return new ItemStack(Material.BARRIER); // Return a barrier as a fallback
        }

        Material material = Material.matchMaterial(section.getString("material", "STONE"));
        if (material == null) {
            plugin.getLogger().log(Level.WARNING, "Invalid material for PlayerShopGUI item at " + path + ". Using STONE.");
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
