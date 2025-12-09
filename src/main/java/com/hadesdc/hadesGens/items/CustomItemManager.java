package com.hadesdc.hadesGens.items;

import com.hadesdc.hadesGens.HadesGens;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.logging.Level;

public class CustomItemManager {

    private final HadesGens plugin;
    public final NamespacedKey customItemIdKey;
    public final NamespacedKey itemTierKey;
    private FileConfiguration upgradeConfig;
    private File upgradeConfigFile;

    public CustomItemManager(HadesGens plugin) {
        this.plugin = plugin;
        this.customItemIdKey = new NamespacedKey(plugin, "custom_item_id");
        this.itemTierKey = new NamespacedKey(plugin, "item_tier");
        setupUpgradeConfig();
    }

    private void setupUpgradeConfig() {
        upgradeConfigFile = new File(plugin.getDataFolder(), "items/upgrades.yml"); // Updated path
        if (!upgradeConfigFile.exists()) {
            plugin.saveResource("items/upgrades.yml", false);
        }
        loadUpgradeConfig();
    }

    public void loadUpgradeConfig() {
        upgradeConfig = YamlConfiguration.loadConfiguration(upgradeConfigFile);
    }

    public void reloadUpgradeConfig() {
        loadUpgradeConfig();
    }

    public ItemStack createTieredItem(String itemId, int tier) {
        if (itemId == null || itemId.isEmpty()) return null;

        if (itemId.startsWith("coinhunter_")) {
            String itemType = itemId.substring("coinhunter_".length());
            switch (itemType) {
                case "sword":
                    return createCoinHunterSword(tier);
                case "helmet":
                case "chestplate":
                case "leggings":
                case "boots":
                    return createCoinHunterArmor(itemType, tier);
                default:
                    plugin.getLogger().warning("Unknown Coin Hunter item type: " + itemType);
                    return null;
            }
        }
        return null;
    }

    public ItemStack createCoinHunterArmor(String armorType, int tier) {
        Material material;
        try {
            material = Material.valueOf("LEATHER_" + armorType.toUpperCase());
        } catch (IllegalArgumentException e) {
            plugin.getLogger().log(Level.WARNING, "Invalid armor type for Coin Hunter Armor: " + armorType, e);
            return null;
        }

        double bonus = getArmorBonusForTier(armorType, tier);
        ItemStack item = new ItemStack(material);
        LeatherArmorMeta meta = (LeatherArmorMeta) item.getItemMeta();
        if (meta == null) return item;

        meta.setDisplayName(ChatColor.RED + "Coin Hunter " + capitalize(armorType) + " " + ChatColor.GRAY + "(Tier " + toRoman(tier) + ")");
        List<String> lore = Arrays.asList(
                ChatColor.GRAY + "Increases Mobcoin drops by " + ChatColor.AQUA + String.format("%.0f", bonus * 100) + "%",
                "",
                ChatColor.DARK_GRAY + "(Unbreakable)"
        );
        meta.setLore(lore);
        meta.setColor(Color.RED);
        meta.setUnbreakable(true);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE);

        meta.getPersistentDataContainer().set(customItemIdKey, PersistentDataType.STRING, "coinhunter_" + armorType);
        meta.getPersistentDataContainer().set(itemTierKey, PersistentDataType.INTEGER, tier);

        item.setItemMeta(meta);
        return item;
    }

    public ItemStack createCoinHunterSword(int tier) {
        double damageBonus = getSwordBonusForTier(tier);
        ItemStack item = new ItemStack(Material.WOODEN_SWORD); // Consider making this configurable or scale with tier
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        meta.setDisplayName(ChatColor.RED + "Coin Hunter Sword " + ChatColor.GRAY + "(Tier " + toRoman(tier) + ")");
        List<String> lore = Arrays.asList(
                ChatColor.GRAY + "Deals " + ChatColor.AQUA + "+" + String.format("%.0f", damageBonus * 100) + "% damage",
                ChatColor.GRAY + "to mobs from spawners.",
                "",
                ChatColor.DARK_GRAY + "(Unbreakable)"
        );
        meta.setLore(lore);
        meta.setUnbreakable(true);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE);

        meta.getPersistentDataContainer().set(customItemIdKey, PersistentDataType.STRING, "coinhunter_sword");
        meta.getPersistentDataContainer().set(itemTierKey, PersistentDataType.INTEGER, tier);

        item.setItemMeta(meta);
        return item;
    }

    public ItemStack createArmorUpgradeFragment() {
        ItemStack item = new ItemStack(Material.AMETHYST_SHARD);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        meta.setDisplayName(ChatColor.DARK_PURPLE + "Armor Upgrade Fragment");
        meta.setLore(Collections.singletonList(ChatColor.GRAY + "A mysterious fragment used to upgrade Coin Hunter gear."));
        meta.getPersistentDataContainer().set(customItemIdKey, PersistentDataType.STRING, "armor_upgrade_fragment");
        item.setItemMeta(meta);
        return item;
    }

    public double getArmorBonusForTier(String armorType, int tier) {
        double baseBonus = upgradeConfig.getDouble("coin-hunter-armor-bonuses." + armorType.toLowerCase(), 0.0);
        return baseBonus * tier;
    }

    public double getSwordBonusForTier(int tier) {
        double baseBonus = upgradeConfig.getDouble("coin-hunter-sword-bonus", 0.0);
        return baseBonus * tier;
    }

    public double getUpgradeCost(int nextTier) {
        return upgradeConfig.getDouble("upgrade-costs." + nextTier, 999999.0); // Default to high cost if not found
    }

    public String toRoman(int number) {
        if (number < 1 || number > 10) { // Limiting to 1-10 for Roman numerals
            return String.valueOf(number);
        }
        String[] romanNumerals = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return romanNumerals[number - 1];
    }

    private String capitalize(String str) {
        if (str == null || str.isEmpty()) return str;
        return str.substring(0, 1).toUpperCase() + str.substring(1);
    }
}
