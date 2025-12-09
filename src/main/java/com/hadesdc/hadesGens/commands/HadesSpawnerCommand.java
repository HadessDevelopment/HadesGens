package com.hadesdc.hadesGens.commands;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.spawners.SpawnerManager;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class HadesSpawnerCommand implements CommandExecutor, TabCompleter {

    private final HadesGens plugin;
    private final SpawnerManager spawnerManager;

    public HadesSpawnerCommand(HadesGens plugin) {
        this.plugin = plugin;
        this.spawnerManager = plugin.getSpawnerManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("hadesgens.command.hadespawner")) {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("hades-spawner-command-messages.no-permission", "&cYou do not have permission to use this command.")));
            return true;
        }

        if (args.length < 1 || args.length > 2) {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("hades-spawner-command-messages.usage", "&cUsage: /hadespawner <EntityType> [player]")));
            return true;
        }

        EntityType type;
        try {
            type = EntityType.valueOf(args[0].toUpperCase());
        } catch (IllegalArgumentException e) {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("hades-spawner-command-messages.invalid-entity-type", "&cInvalid EntityType: %type%"))
                    .replace("%type%", args[0]));
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("hades-spawner-command-messages.available-types", "&cAvailable types: %types%"))
                    .replace("%types%", Arrays.stream(EntityType.values()).filter(EntityType::isSpawnable).map(Enum::name).collect(Collectors.joining(", "))));
            return true;
        }

        Player targetPlayer = null;
        if (args.length == 2) {
            targetPlayer = plugin.getServer().getPlayer(args[1]);
            if (targetPlayer == null) {
                sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("hades-spawner-command-messages.player-not-found", "&cPlayer '%player_name%' not found."))
                        .replace("%player_name%", args[1]));
                return true;
            }
        } else if (sender instanceof Player) {
            targetPlayer = (Player) sender;
        } else {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("hades-spawner-command-messages.specify-player-console", "&cYou must specify a player when running this command from console.")));
            return true;
        }

        ItemStack spawnerItem = spawnerManager.createSpawnerItemStack(type, 1);
        targetPlayer.getInventory().addItem(spawnerItem);
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("hades-spawner-command-messages.success", "&aGave %player_name% a %entity_type% spawner."))
                .replace("%player_name%", targetPlayer.getName())
                .replace("%entity_type%", type.name().toLowerCase()));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return Arrays.stream(EntityType.values())
                    .filter(EntityType::isSpawnable)
                    .map(Enum::name)
                    .filter(name -> name.startsWith(args[0].toUpperCase()))
                    .collect(Collectors.toList());
        }
        if (args.length == 2) {
            return plugin.getServer().getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.startsWith(args[1]))
                    .collect(Collectors.toList());
        }
        return new ArrayList<>();
    }
}
