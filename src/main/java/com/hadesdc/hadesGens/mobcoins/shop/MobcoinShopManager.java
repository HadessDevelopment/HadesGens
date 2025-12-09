package com.hadesdc.hadesGens.mobcoins.shop;

import com.hadesdc.hadesGens.HadesGens;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.NamespacedKey;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.stream.Collectors;

public class MobcoinShopManager {

    private final HadesGens plugin;
    private final Map<String, ShopGUI> shopPages = new HashMap<>();
    private final Map<Enchantment, Double> enchantmentCosts = new HashMap<>();

    public MobcoinShopManager(HadesGens plugin) {
        this.plugin = plugin;
        loadShopConfig();
    }

    public void loadShopConfig() {
        shopPages.clear();
        enchantmentCosts.clear();
        File shopFolder = new File(plugin.getDataFolder(), "mobcoinshop");
        if (!shopFolder.exists()) {
            shopFolder.mkdirs();
        }

        File guiConfigFile = new File(shopFolder, "gui.yml");
        if (!guiConfigFile.exists()) {
            plugin.saveResource("mobcoinshop/gui.yml", false);
        }

        // Save default armor and upgrade files only if they don't exist
        saveResourceIfNotExists("mobcoinshop/armor/coinhunter_helmet_t1.yml");
        saveResourceIfNotExists("mobcoinshop/armor/coinhunter_chestplate_t1.yml");
        saveResourceIfNotExists("mobcoinshop/armor/coinhunter_leggings_t1.yml");
        saveResourceIfNotExists("mobcoinshop/armor/coinhunter_boots_t1.yml");
        saveResourceIfNotExists("mobcoinshop/armor/coinhunter_sword_t1.yml");
        saveResourceIfNotExists("mobcoinshop/upgrades/armor_upgrade_fragment.yml");


        FileConfiguration config = YamlConfiguration.loadConfiguration(guiConfigFile);

        ConfigurationSection pagesSection = config.getConfigurationSection("pages");
        if (pagesSection == null) {
            plugin.getLogger().severe("Missing 'pages' section in mobcoinshop/gui.yml. Shop will be empty.");
            return;
        }

        for (String pageId : pagesSection.getKeys(false)) {
            ConfigurationSection pageConfig = pagesSection.getConfigurationSection(pageId);
            if (pageConfig == null) continue;

            String title = ChatColor.translateAlternateColorCodes('&', pageConfig.getString("title", "&8Mobcoin Shop"));
            int size = pageConfig.getInt("size", 54);

            // Streamlined filler item logic
            ItemStack fillerItem = createFillerItem(pageConfig.getConfigurationSection("filler-item"));


            Map<Integer, ShopItem> items = new HashMap<>();
            ConfigurationSection itemsSection = pageConfig.getConfigurationSection("items");
            if (itemsSection == null) {
                plugin.getLogger().warning("Page '" + pageId + "' has no 'items' section.");
                continue;
            }

            for (String key : itemsSection.getKeys(false)) {
                ConfigurationSection itemConfig = itemsSection.getConfigurationSection(key);
                if (itemConfig == null) continue;

                try {
                    Material material = Material.matchMaterial(itemConfig.getString("item.material"));
                    if (material == null) {
                        plugin.getLogger().warning("Item '" + key + "' in page '" + pageId + "' has invalid material: " + itemConfig.getString("item.material"));
                        continue;
                    }
                    ItemStack displayItem = new ItemStack(material);
                    ItemMeta meta = displayItem.getItemMeta();
                    if (meta == null) {
                        plugin.getLogger().warning("Item '" + key + "' in page '" + pageId + "' has no ItemMeta for material " + material.name() + ". Skipping.");
                        continue;
                    }

                    meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', itemConfig.getString("item.name")));
                    List<String> lore = itemConfig.getStringList("item.lore").stream()
                            .map(line -> ChatColor.translateAlternateColorCodes('&', line))
                            .collect(Collectors.toList());
                    meta.setLore(lore);

                    if (meta instanceof LeatherArmorMeta && itemConfig.contains("item.color")) {
                        try {
                            String[] rgb = itemConfig.getString("item.color").split(",");
                            Color color = Color.fromRGB(Integer.parseInt(rgb[0]), Integer.parseInt(rgb[1]), Integer.parseInt(rgb[2]));
                            ((LeatherArmorMeta) meta).setColor(color);
                        } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
                            plugin.getLogger().warning("Item '" + key + "' in page '" + pageId + "' has invalid 'item.color' format: " + itemConfig.getString("item.color"));
                        }
                    }
                    
                    displayItem.setItemMeta(meta);

                    double cost = itemConfig.getDouble("cost");
                    String action = itemConfig.getString("action");
                    int slot = itemConfig.getInt("slot");

                    ShopItem shopItem = new ShopItem(key, displayItem, cost, action, slot);
                    items.put(slot, shopItem);
                    plugin.getLogger().info("Loaded shop item: " + key + " for page " + pageId);
                } catch (Exception e) {
                    plugin.getLogger().log(Level.SEVERE, "Failed to load shop item '" + key + "' in page '" + pageId + "': " + e.getMessage(), e);
                }
            }
            shopPages.put(pageId, new ShopGUI(pageId, title, size, fillerItem, items));
        }

        ConfigurationSection enchantmentsSection = plugin.getGeneralSettings().getConfigurationSection("enchantments");
        if (enchantmentsSection != null) {
            for (String enchantKey : enchantmentsSection.getKeys(false)) {
                try {
                    Enchantment enchantment = Enchantment.getByKey(NamespacedKey.minecraft(enchantKey.toLowerCase()));
                    if (enchantment != null) {
                        double cost = enchantmentsSection.getDouble(enchantKey + ".cost");
                        enchantmentCosts.put(enchantment, cost);
                    } else {
                        plugin.getLogger().warning("Invalid enchantment key in gui.yml: " + enchantKey + ". Enchantment not found.");
                    }
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Invalid enchantment key in gui.yml: " + enchantKey + ". Error: " + e.getMessage());
                }
            }
        }
    }

    private void saveResourceIfNotExists(String resourcePath) {
        File file = new File(plugin.getDataFolder(), resourcePath);
        if (!file.exists()) {
            plugin.saveResource(resourcePath, false);
        }
    }

    private ItemStack createFillerItem(ConfigurationSection fillerSection) {
        Material material = Material.BLACK_STAINED_GLASS_PANE;
        String name = " ";

        if (fillerSection != null) {
            String materialName = fillerSection.getString("material");
            if (materialName != null) {
                Material configMaterial = Material.matchMaterial(materialName);
                if (configMaterial != null) {
                    material = configMaterial;
                } else {
                    plugin.getLogger().warning("Invalid filler-item material: " + materialName + ". Using default BLACK_STAINED_GLASS_PANE.");
                }
            }
            name = fillerSection.getString("name", name);
        }

        ItemStack filler = new ItemStack(material);
        ItemMeta fillerMeta = filler.getItemMeta();
        if (fillerMeta != null) {
            fillerMeta.setDisplayName(ChatColor.translateAlternateColorCodes('&', name));
            filler.setItemMeta(fillerMeta);
        }
        return filler;
    }

    public ShopGUI getShopPage(String id) {
        return shopPages.get(id);
    }

    public Map<String, ShopGUI> getShopPages() {
        return shopPages;
    }

    public Map<Enchantment, Double> getEnchantmentCosts() {
        return enchantmentCosts;
    }
}
