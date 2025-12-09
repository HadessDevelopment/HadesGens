package com.hadesdc.hadesGens.commands;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.island.upgrades.IslandUpgradeManager;
import com.hadesdc.hadesGens.island.upgrades.IslandUpgradeType;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class GiveIslandUpgradeCommand implements CommandExecutor, TabCompleter {

    private final HadesGens plugin;
    private final IslandUpgradeManager upgradeManager;

    public GiveIslandUpgradeCommand(HadesGens plugin) {
        this.plugin = plugin;
        this.upgradeManager = plugin.getIslandUpgradeManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("hadesgens.command.giveislandupgrade")) {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("give-island-upgrade-command-messages.no-permission", "&cYou do not have permission to use this command.")));
            return true;
        }

        if (args.length < 1 || args.length > 3) {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("give-island-upgrade-command-messages.usage", "&cUsage: /giveislandupgrade <type> [level] [player]")));
            return true;
        }

        IslandUpgradeType type;
        try {
            type = IslandUpgradeType.valueOf(args[0].toUpperCase());
        } catch (IllegalArgumentException e) {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("give-island-upgrade-command-messages.invalid-upgrade-type", "&cInvalid upgrade type: %type%. Available: %types%"))
                    .replace("%type%", args[0])
                    .replace("%types%", Arrays.stream(IslandUpgradeType.values()).map(Enum::name).collect(Collectors.joining(", "))));
            return true;
        }

        int level = 1;
        if (args.length >= 2) {
            try {
                level = Integer.parseInt(args[1]);
                if (level <= 0) {
                    sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("give-island-upgrade-command-messages.invalid-level", "&cInvalid level: %level%. Must be a positive integer."))
                            .replace("%level%", args[1]));
                    return true;
                }
            } catch (NumberFormatException e) {
                sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("give-island-upgrade-command-messages.invalid-level", "&cInvalid level: %level%. Must be a positive integer."))
                        .replace("%level%", args[1]));
                return true;
            }
        }

        Player targetPlayer = null;
        if (args.length == 3) {
            targetPlayer = plugin.getServer().getPlayer(args[2]);
            if (targetPlayer == null) {
                sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("give-island-upgrade-command-messages.player-not-found", "&cPlayer '%player_name%' not found."))
                        .replace("%player_name%", args[2]));
                return true;
            }
        } else if (sender instanceof Player) {
            targetPlayer = (Player) sender;
        } else {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("hades-spawner-command-messages.specify-player-console", "&cYou must specify a player when running this command from console.")));
            return true;
        }

        ItemStack upgradeItem = upgradeManager.createUpgradeItem(type, level);
        targetPlayer.getInventory().addItem(upgradeItem);
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("give-island-upgrade-command-messages.success", "&aGave %player_name% a Level %level% %type% Island Upgrade."))
                .replace("%player_name%", targetPlayer.getName())
                .replace("%level%", String.valueOf(level))
                .replace("%type%", type.getDisplayName()));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return Arrays.stream(IslandUpgradeType.values())
                    .map(Enum::name)
                    .filter(name -> name.startsWith(args[0].toUpperCase()))
                    .collect(Collectors.toList());
        }
        if (args.length == 3) {
            return plugin.getServer().getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.startsWith(args[2]))
                    .collect(Collectors.toList());
        }
        return new ArrayList<>();
    }
}
