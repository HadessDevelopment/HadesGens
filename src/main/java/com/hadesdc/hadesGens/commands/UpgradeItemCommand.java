package com.hadesdc.hadesGens.commands;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.items.CustomItemManager;
import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public class UpgradeItemCommand implements CommandExecutor {

    private final HadesGens plugin;
    private final CustomItemManager itemManager;
    private final NamespacedKey customItemIdKey;
    private final NamespacedKey itemTierKey;

    public UpgradeItemCommand(HadesGens plugin) {
        this.plugin = plugin;
        this.itemManager = plugin.getCustomItemManager();
        this.customItemIdKey = itemManager.customItemIdKey;
        this.itemTierKey = itemManager.itemTierKey;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("upgrade-item-command-messages.player-only", "This command can only be run by a player.")));
            return true;
        }

        Player player = (Player) sender;
        PlayerInventory inventory = player.getInventory();
        ItemStack itemToUpgrade = inventory.getItemInMainHand();

        if (itemToUpgrade == null || !itemToUpgrade.hasItemMeta()) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("upgrade-item-command-messages.not-holding-item", "You must be holding a Coin Hunter item to upgrade it.")));
            return true;
        }

        ItemMeta meta = itemToUpgrade.getItemMeta();
        if (meta == null) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("upgrade-item-command-messages.no-metadata", "This item has no metadata and cannot be upgraded.")));
            return true;
        }

        String itemId = meta.getPersistentDataContainer().get(customItemIdKey, PersistentDataType.STRING);
        Integer currentTier = meta.getPersistentDataContainer().get(itemTierKey, PersistentDataType.INTEGER);

        if (itemId == null || !itemId.startsWith("coinhunter_") || currentTier == null) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("upgrade-item-command-messages.not-upgradable", "This is not an upgradable Coin Hunter item.")));
            return true;
        }

        if (currentTier >= 10) { // Max tier limit changed to 10
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("upgrade-item-command-messages.max-tier", "This item is already at the maximum tier.")));
            return true;
        }

        ItemStack fragment = findUpgradeFragment(inventory);
        if (fragment == null) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("upgrade-item-command-messages.no-fragment", "You need an Armor Upgrade Fragment to do that!")));
            return true;
        }

        ItemStack upgradedItem = itemManager.createTieredItem(itemId, currentTier + 1);
        if (upgradedItem == null) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("upgrade-item-command-messages.upgrade-failed", "Failed to create upgraded item. Please contact an administrator.")));
            return true;
        }

        fragment.setAmount(fragment.getAmount() - 1);
        inventory.setItemInMainHand(upgradedItem);

        player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("upgrade-item-command-messages.success", "Your item has been upgraded to Tier %tier%!"))
                .replace("%tier%", String.valueOf(currentTier + 1)));
        player.updateInventory();
        return true;
    }

    private ItemStack findUpgradeFragment(PlayerInventory inventory) {
        for (ItemStack item : inventory.getContents()) {
            if (item != null && item.hasItemMeta()) {
                ItemMeta meta = item.getItemMeta();
                if (meta != null) {
                    String itemId = meta.getPersistentDataContainer().get(customItemIdKey, PersistentDataType.STRING);
                    if (itemId != null && itemId.equals("armor_upgrade_fragment")) {
                        return item;
                    }
                }
            }
        }
        return null;
    }
}
