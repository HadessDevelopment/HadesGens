package com.hadesdc.hadesGens.commands;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.items.CustomItemManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class GiveTieredItemCommand implements CommandExecutor {

    private final HadesGens plugin;
    private final CustomItemManager itemManager;

    public GiveTieredItemCommand(HadesGens plugin) {
        this.plugin = plugin;
        this.itemManager = plugin.getCustomItemManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length != 3) {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("give-tiered-item-command-messages.usage", "&cUsage: /givetiereditem <player> <itemId> <tier>")));
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("give-tiered-item-command-messages.player-not-found", "&cPlayer not found.")));
            return true;
        }

        String itemId = args[1];
        int tier;
        try {
            tier = Integer.parseInt(args[2]);
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("give-tiered-item-command-messages.invalid-tier", "&cInvalid tier.")));
            return true;
        }

        ItemStack item = itemManager.createTieredItem(itemId, tier);
        if (item != null) {
            target.getInventory().addItem(item);
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("give-tiered-item-command-messages.success", "&aGave %player% a %item_id% (Tier %tier%)."))
                    .replace("%player%", target.getName())
                    .replace("%item_id%", itemId)
                    .replace("%tier%", String.valueOf(tier)));
        } else {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("give-tiered-item-command-messages.invalid-item", "&cInvalid item ID or tier.")));
        }
        return true;
    }
}
