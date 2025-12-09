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

public class UpgradeArmorCommand implements CommandExecutor {

    private final HadesGens plugin;
    private final CustomItemManager itemManager;
    private final NamespacedKey customItemIdKey;
    private final NamespacedKey itemTierKey;

    public UpgradeArmorCommand(HadesGens plugin) {
        this.plugin = plugin;
        this.itemManager = plugin.getCustomItemManager();
        this.customItemIdKey = itemManager.customItemIdKey;
        this.itemTierKey = itemManager.itemTierKey;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("upgrade-armor-command-messages.player-only", "This command can only be run by a player.")));
            return true;
        }

        Player player = (Player) sender;
        PlayerInventory inventory = player.getInventory();
        ItemStack armorToUpgrade = inventory.getItemInMainHand();

        if (armorToUpgrade == null || !armorToUpgrade.hasItemMeta()) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("upgrade-armor-command-messages.not-holding-armor", "You must be holding a piece of Coin Hunter armor to upgrade it.")));
            return true;
        }

        ItemMeta meta = armorToUpgrade.getItemMeta();
        if (meta == null) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("upgrade-armor-command-messages.no-metadata", "This armor has no metadata and cannot be upgraded.")));
            return true;
        }

        String itemId = meta.getPersistentDataContainer().get(customItemIdKey, PersistentDataType.STRING);
        Integer currentTier = meta.getPersistentDataContainer().get(itemTierKey, PersistentDataType.INTEGER);

        if (itemId == null || !itemId.startsWith("coinhunter_") || currentTier == null) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("upgrade-armor-command-messages.not-upgradable", "This is not an upgradable piece of armor.")));
            return true;
        }

        if (currentTier >= 5) { // Max tier limit
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("upgrade-armor-command-messages.max-tier", "This armor is already at the maximum tier.")));
            return true;
        }

        ItemStack fragment = findUpgradeFragment(inventory);
        if (fragment == null) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("upgrade-armor-command-messages.no-fragment", "You need an Armor Upgrade Fragment to do that!")));
            return true;
        }

        // Upgrade the armor
        String armorType = itemId.replace("coinhunter_", "");
        ItemStack upgradedArmor = itemManager.createCoinHunterArmor(armorType, currentTier + 1);

        if (upgradedArmor == null) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("upgrade-armor-command-messages.upgrade-failed", "Failed to create upgraded armor. Please contact an administrator.")));
            return true;
        }

        // Consume items and give the new armor
        fragment.setAmount(fragment.getAmount() - 1);
        inventory.setItemInMainHand(upgradedArmor);

        player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("upgrade-armor-command-messages.success", "Your armor has been upgraded to Tier %tier%!"))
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
