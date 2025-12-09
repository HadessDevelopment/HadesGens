package com.hadesdc.hadesGens.commands;

import com.hadesdc.hadesGens.HadesGens;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class MobcoinShopCommand implements CommandExecutor {

    private final HadesGens plugin;

    public MobcoinShopCommand(HadesGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-shop-command-messages.player-only", "&cThis command can only be run by a player.")));
            return true;
        }

        Player player = (Player) sender;
        plugin.getMobcoinShopGUI().openShopPage(player, "main"); // Open the "main" page
        return true;
    }
}
