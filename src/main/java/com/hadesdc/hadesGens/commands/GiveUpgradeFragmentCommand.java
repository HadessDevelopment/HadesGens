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

public class GiveUpgradeFragmentCommand implements CommandExecutor {

    private final HadesGens plugin;
    private final CustomItemManager itemManager;

    public GiveUpgradeFragmentCommand(HadesGens plugin) {
        this.plugin = plugin;
        this.itemManager = plugin.getCustomItemManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("hadesgens.command.giveupgradefragment")) {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("give-upgrade-fragment-command-messages.no-permission", "&cYou do not have permission to use this command.")));
            return true;
        }

        if (args.length < 1 || args.length > 2) {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("give-upgrade-fragment-command-messages.usage", "&cUsage: /giveupgradefragment <player> [amount]")));
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("give-upgrade-fragment-command-messages.player-not-found", "&cPlayer '%player_name%' not found."))
                    .replace("%player_name%", args[0]));
            return true;
        }

        int amount = 1;
        if (args.length == 2) {
            try {
                amount = Integer.parseInt(args[1]);
                if (amount <= 0) {
                    sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("give-upgrade-fragment-command-messages.invalid-amount", "&cInvalid amount: %amount%. Must be a positive integer."))
                            .replace("%amount%", args[1]));
                    return true;
                }
            } catch (NumberFormatException e) {
                sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("give-upgrade-fragment-command-messages.invalid-amount", "&cInvalid amount: %amount%. Must be a positive integer."))
                        .replace("%amount%", args[1]));
                return true;
            }
        }

        ItemStack fragment = itemManager.createArmorUpgradeFragment();
        fragment.setAmount(amount); // Set the amount for the item stack
        target.getInventory().addItem(fragment);

        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("give-upgrade-fragment-command-messages.success", "&aGave %player_name% %amount% Armor Upgrade Fragment(s)."))
                .replace("%player_name%", target.getName())
                .replace("%amount%", String.valueOf(amount)));
        return true;
    }
}
