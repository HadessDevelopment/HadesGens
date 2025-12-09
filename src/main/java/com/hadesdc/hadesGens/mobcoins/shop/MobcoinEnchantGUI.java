package com.hadesdc.hadesGens.mobcoins.shop;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.gui.GUIItemManager;
import com.hadesdc.hadesGens.items.CustomItemManager;
import com.hadesdc.hadesGens.mobcoins.MobcoinManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class MobcoinEnchantGUI {

    private final HadesGens plugin;
    private final MobcoinManager mobcoinManager;
    private final CustomItemManager customItemManager;
    private final MobcoinShopManager mobcoinShopManager;
    private final GUIItemManager guiItemManager;

    public MobcoinEnchantGUI(HadesGens plugin) {
        this.plugin = plugin;
        this.mobcoinManager = plugin.getMobcoinManager();
        this.customItemManager = plugin.getCustomItemManager();
        this.mobcoinShopManager = plugin.getMobcoinShopManager();
        this.guiItemManager = new GUIItemManager(plugin);
    }

    public void openEnchantGUI(Player player) {
        String guiTitle = ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("gui-titles.mobcoin-enchant-gui", "&8Enchantment Shop"));
        Inventory gui = Bukkit.createInventory(null, 27, guiTitle);

        ItemStack filler = guiItemManager.createGuiItem("mobcoin-enchant-gui-items.filler-item");

        for (int i = 0; i < 27; i++) {
            if (i < 9 || i > 17) {
                gui.setItem(i, filler);
            }
        }

        int slot = 10;
        for (Map.Entry<Enchantment, Double> entry : mobcoinShopManager.getEnchantmentCosts().entrySet()) {
            Enchantment enchant = entry.getKey();
            double cost = entry.getValue();

            ItemStack enchantItem = guiItemManager.createGuiItem("mobcoin-enchant-gui-items.enchant-item");
            ItemMeta meta = enchantItem.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(ChatColor.AQUA + capitalize(enchant.getKey().getKey()) + " " + toRoman(enchant.getMaxLevel()));
                
                List<String> lore = plugin.getGeneralSettings().getStringList("mobcoin-enchant-gui-items.enchant-item.lore").stream()
                        .map(line -> ChatColor.translateAlternateColorCodes('&', line)
                                .replace("%cost%", String.valueOf(cost)))
                        .collect(Collectors.toList());
                meta.setLore(lore);

                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
                enchantItem.setItemMeta(meta);

                // Store enchantment data in PDC
                meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "enchant_id"), PersistentDataType.STRING, enchant.getKey().toString());
                meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "enchant_level"), PersistentDataType.INTEGER, enchant.getMaxLevel());
                meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "enchant_cost"), PersistentDataType.DOUBLE, cost);
                enchantItem.setItemMeta(meta); // Set meta back after modifying PDC
            }
            gui.setItem(slot++, enchantItem);
        }

        player.openInventory(gui);
    }

    private String capitalize(String str) {
        if (str == null || str.isEmpty()) return str;
        return str.substring(0, 1).toUpperCase() + str.substring(1).toLowerCase();
    }

    private String toRoman(int number) {
        if (number < 1 || number > 10) {
            return String.valueOf(number);
        }
        String[] romanNumerals = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        return romanNumerals[number - 1];
    }
}
