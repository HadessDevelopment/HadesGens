package com.hadesdc.hadesGens.commands;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.mobcoins.MobcoinManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.TabCompleter;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class MobcoinCommand implements CommandExecutor, TabCompleter {

    private final HadesGens plugin;
    private final MobcoinManager mobcoinManager;

    public MobcoinCommand(HadesGens plugin) {
        this.plugin = plugin;
        this.mobcoinManager = plugin.getMobcoinManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("hadesgens.command.mobcoin")) {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-command-messages.no-permission", "&cYou do not have permission to use this command.")));
            return true;
        }

        if (args.length < 3) {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-command-messages.usage", "&cUsage: /mobcoin <add|remove|set|pay> <player> <amount>")));
            return true;
        }

        String subCommand = args[0].toLowerCase();
        Player targetPlayer = Bukkit.getPlayer(args[1]);
        double amount;

        if (targetPlayer == null) {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-command-messages.player-not-found", "&cPlayer '%player_name%' not found."))
                    .replace("%player_name%", args[1]));
            return true;
        }

        try {
            amount = Double.parseDouble(args[2]);
            if (amount < 0) {
                sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-command-messages.amount-positive", "&cAmount must be a positive number.")));
                return true;
            }
        } catch (NumberFormatException e) {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-command-messages.invalid-amount", "&cInvalid amount: %amount%"))
                    .replace("%amount%", args[2]));
            return true;
        }

        String messagePrefix = ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-command-messages.prefix", "&e[Mobcoins] "));

        switch (subCommand) {
            case "add":
                mobcoinManager.addMobcoins(targetPlayer.getUniqueId(), amount);
                sender.sendMessage(messagePrefix + ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-command-messages.add-sender", "&aAdded %amount% mobcoins to %player_name%."))
                        .replace("%amount%", String.valueOf(amount))
                        .replace("%player_name%", targetPlayer.getName()));
                targetPlayer.sendMessage(messagePrefix + ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-command-messages.add-target", "&aYou received %amount% mobcoins."))
                        .replace("%amount%", String.valueOf(amount)));
                break;
            case "remove":
                if (mobcoinManager.takeMobcoins(targetPlayer.getUniqueId(), amount)) {
                    sender.sendMessage(messagePrefix + ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-command-messages.remove-sender", "&aRemoved %amount% mobcoins from %player_name%."))
                            .replace("%amount%", String.valueOf(amount))
                            .replace("%player_name%", targetPlayer.getName()));
                    targetPlayer.sendMessage(messagePrefix + ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-command-messages.remove-target", "&cYou lost %amount% mobcoins."))
                            .replace("%amount%", String.valueOf(amount)));
                } else {
                    sender.sendMessage(messagePrefix + ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-command-messages.not-enough-mobcoins", "&c%player_name% does not have enough mobcoins."))
                            .replace("%player_name%", targetPlayer.getName()));
                }
                break;
            case "set":
                mobcoinManager.setBalance(targetPlayer.getUniqueId(), amount);
                sender.sendMessage(messagePrefix + ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-command-messages.set-sender", "&aSet %player_name%'s mobcoins to %amount%."))
                        .replace("%amount%", String.valueOf(amount))
                        .replace("%player_name%", targetPlayer.getName()));
                targetPlayer.sendMessage(messagePrefix + ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-command-messages.set-target", "&eYour mobcoins have been set to %amount%."))
                        .replace("%amount%", String.valueOf(amount)));
                break;
            case "pay":
                if (!(sender instanceof Player)) {
                    sender.sendMessage(ChatColor.RED + "Only players can use the pay subcommand.");
                    return true;
                }
                Player payingPlayer = (Player) sender;
                if (payingPlayer.getUniqueId().equals(targetPlayer.getUniqueId())) {
                    payingPlayer.sendMessage(messagePrefix + ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-command-messages.pay-self", "&cYou cannot pay yourself.")));
                    return true;
                }
                if (mobcoinManager.takeMobcoins(payingPlayer.getUniqueId(), amount)) {
                    mobcoinManager.addMobcoins(targetPlayer.getUniqueId(), amount);
                    payingPlayer.sendMessage(messagePrefix + ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-command-messages.pay-sender", "&aYou sent %amount% mobcoins to %player_name%."))
                            .replace("%amount%", String.valueOf(amount))
                            .replace("%player_name%", targetPlayer.getName()));
                    targetPlayer.sendMessage(messagePrefix + ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-command-messages.pay-target", "&aYou received %amount% mobcoins from %player_name%."))
                            .replace("%amount%", String.valueOf(amount))
                            .replace("%player_name%", payingPlayer.getName()));
                } else {
                    payingPlayer.sendMessage(messagePrefix + ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-command-messages.not-enough-mobcoins", "&cYou do not have enough mobcoins."))
                            .replace("%player_name%", "You")); // Customize message for self
                }
                break;
            default:
                sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-command-messages.usage", "&cUsage: /mobcoin <add|remove|set|pay> <player> <amount>")));
                break;
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> subcommands = new ArrayList<>(Arrays.asList("add", "remove", "set"));
            if (sender instanceof Player) {
                subcommands.add("pay");
            }
            return subcommands.stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }
        if (args.length == 2) {
            // For add, remove, set, pay - suggest online players
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
        }
        if (args.length == 3) {
            // For add, remove, set, pay - suggest amounts
            return Arrays.asList("1", "10", "100", "1000").stream()
                    .filter(s -> s.startsWith(args[2]))
                    .collect(Collectors.toList());
        }
        return new ArrayList<>();
    }
}
