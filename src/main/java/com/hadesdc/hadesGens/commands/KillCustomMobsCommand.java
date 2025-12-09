package com.hadesdc.hadesGens.commands;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.spawners.SpawnerManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.persistence.PersistentDataType;

public class KillCustomMobsCommand implements CommandExecutor {

    private final HadesGens plugin;
    private final SpawnerManager spawnerManager;

    public KillCustomMobsCommand(HadesGens plugin) {
        this.plugin = plugin;
        this.spawnerManager = plugin.getSpawnerManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("hadesgens.command.killcustommobs")) {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("kill-custom-mobs-command-messages.no-permission", "&cYou do not have permission to use this command.")));
            return true;
        }

        int killedCount = 0;
        for (org.bukkit.World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (entity instanceof LivingEntity && entity.getPersistentDataContainer().has(spawnerManager.getSpawnerStackKey(), PersistentDataType.INTEGER)) {
                    entity.remove();
                    killedCount++;
                }
            }
        }

        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("kill-custom-mobs-command-messages.success", "&aKilled %count% custom spawner mobs across all worlds."))
                .replace("%count%", String.valueOf(killedCount)));
        return true;
    }
}
