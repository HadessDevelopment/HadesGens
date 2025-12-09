package com.hadesdc.hadesGens.commands;

import com.hadesdc.hadesGens.HadesGens;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class GenCommand implements CommandExecutor {

    private final HadesGens plugin;

    public GenCommand(HadesGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player) {
            Player player = (Player) sender;
            plugin.getGenGUI().openGenGUI(player);
        } else {
            sender.sendMessage("This command can only be run by a player.");
        }
        return true;
    }
}
