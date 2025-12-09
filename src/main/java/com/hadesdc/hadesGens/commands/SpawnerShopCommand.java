package com.hadesdc.hadesGens.commands;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.spawners.SpawnerShopGUI;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SpawnerShopCommand implements CommandExecutor {

    private final HadesGens plugin;
    private final SpawnerShopGUI spawnerShopGUI;

    public SpawnerShopCommand(HadesGens plugin) {
        this.plugin = plugin;
        this.spawnerShopGUI = new SpawnerShopGUI(plugin);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "This command can only be run by a player.");
            return true;
        }

        Player player = (Player) sender;
        spawnerShopGUI.openSpawnerShopGUI(player);
        return true;
    }
}
