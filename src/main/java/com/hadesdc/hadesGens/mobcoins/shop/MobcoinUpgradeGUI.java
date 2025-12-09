package com.hadesdc.hadesGens.mobcoins.shop;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.gui.GUIItemManager;
import com.hadesdc.hadesGens.items.CustomItemManager;
import com.hadesdc.hadesGens.mobcoins.MobcoinManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class MobcoinUpgradeGUI {

    private final HadesGens plugin;
    private final MobcoinManager mobcoinManager;
    private final CustomItemManager customItemManager;
    private final GUIItemManager guiItemManager;
    private static final Map<Inventory, Player> openUpgradeInventories = new HashMap<>();

    public MobcoinUpgradeGUI(HadesGens plugin) {
        this.plugin = plugin;
        this.mobcoinManager = plugin.getMobcoinManager();
        this.customItemManager = plugin.getCustomItemManager();
        this.guiItemManager = new GUIItemManager(plugin);
    }

    public void openUpgradeGUI(Player player) {
        String guiTitle = ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("gui-titles.mobcoin-upgrade-gui", "&8Upgrade Gear"));
        Inventory gui = Bukkit.createInventory(null, 27, guiTitle);

        ItemStack itemToUpgrade = player.getInventory().getItemInMainHand();
        if (itemToUpgrade == null || !itemToUpgrade.hasItemMeta() || !itemToUpgrade.getItemMeta().getPersistentDataContainer().has(customItemManager.customItemIdKey, PersistentDataType.STRING)) {
            player.sendMessage(ChatColor.RED + "You must be holding a Coin Hunter item to upgrade it!");
            return;
        }

        ItemMeta meta = itemToUpgrade.getItemMeta();
        String itemId = meta.getPersistentDataContainer().get(customItemManager.customItemIdKey, PersistentDataType.STRING);
        int currentTier = meta.getPersistentDataContainer().get(customItemManager.itemTierKey, PersistentDataType.INTEGER);

        if (currentTier >= 10) { // Max tier is 10
            player.sendMessage(ChatColor.RED + "This item is already at the maximum tier.");
            return;
        }

        // Display current item
        gui.setItem(11, itemToUpgrade);

        // Display upgrade button
        ItemStack upgradeButton = guiItemManager.createGuiItem("mobcoin-upgrade-gui-items.upgrade-button");
        ItemMeta upgradeMeta = upgradeButton.getItemMeta();
        if (upgradeMeta != null) {
            int nextTier = currentTier + 1;
            double upgradeCost = customItemManager.getUpgradeCost(nextTier);

            String displayName = ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-upgrade-gui-items.upgrade-button.display-name", "&aUpgrade to Tier %tier%"));
            upgradeMeta.setDisplayName(displayName.replace("%tier%", customItemManager.toRoman(nextTier)));
            
            List<String> lore = plugin.getGeneralSettings().getStringList("mobcoin-upgrade-gui-items.upgrade-button.lore").stream()
                    .map(line -> ChatColor.translateAlternateColorCodes('&', line)
                            .replace("%cost%", String.valueOf(upgradeCost)))
                    .collect(Collectors.toList());
            upgradeMeta.setLore(lore);
            upgradeButton.setItemMeta(upgradeMeta);
        }
        gui.setItem(15, upgradeButton);

        // Add back button
        gui.setItem(18, guiItemManager.createGuiItem("mobcoin-upgrade-gui-items.back-button")); // Bottom-left corner

        player.openInventory(gui);
        openUpgradeInventories.put(gui, player);
    }

    public static Player getPlayerFromGUI(Inventory inventory) {
        return openUpgradeInventories.get(inventory);
    }

    public static void removeUpgradeGUI(Inventory inventory) {
        openUpgradeInventories.remove(inventory);
    }
}
