package com.hadesdc.hadesGens.commands;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.minions.Minion;
import com.hadesdc.hadesGens.minions.MinionManager;
import com.hadesdc.hadesGens.minions.MinionType;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public class MinionDebugCommand implements CommandExecutor {

    private final HadesGens plugin;
    private final MinionManager minionManager;

    public MinionDebugCommand(HadesGens plugin) {
        this.plugin = plugin;
        this.minionManager = plugin.getMinionManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-debug-command-messages.player-only", "This command can only be run by a player.")));
            return true;
        }

        Player player = (Player) sender;

        if (!player.hasPermission("hadesgens.miniondebug")) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-debug-command-messages.no-permission", "You do not have permission to use this command.")));
            return true;
        }

        if (args.length == 0) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-debug-command-messages.help-header", "--- Minion Debug Help ---")));
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-debug-command-messages.help-status", "/miniondebug status - Check minion system status.")));
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-debug-command-messages.help-list", "/miniondebug list - List all active minions.")));
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-debug-command-messages.help-reload", "/miniondebug reload - Reload minion configurations.")));
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "status":
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', minionManager.isMinionsEnabled() ? plugin.getGeneralSettings().getString("minion-debug-command-messages.status-enabled", "&eMinion System Enabled: &aTrue") : plugin.getGeneralSettings().getString("minion-debug-command-messages.status-disabled", "&eMinion System Enabled: &cFalse")));
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-debug-command-messages.status-loaded-types", "&eLoaded Minion Types: &b%count%"))
                        .replace("%count%", String.valueOf(minionManager.getAllMinionTypes().size())));
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', minionManager.isDebugMode() ? plugin.getGeneralSettings().getString("minion-debug-command-messages.status-debug-mode-enabled", "&eDebug Mode: &aTrue") : plugin.getGeneralSettings().getString("minion-debug-command-messages.status-debug-mode-disabled", "&eDebug Mode: &cFalse")));
                return true;
            case "list":
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-debug-command-messages.list-header", "&e--- Active Minions ---")));
                if (minionManager.getAllMinions().isEmpty()) {
                    player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-debug-command-messages.list-no-minions", "&7No minions currently active.")));
                    return true;
                }
                for (Map.Entry<UUID, List<Minion>> entry : minionManager.getAllMinions().entrySet()) {
                    Player owner = plugin.getServer().getPlayer(entry.getKey());
                    player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-debug-command-messages.list-owner-format", "&bOwner: %owner_name%"))
                            .replace("%owner_name%", (owner != null ? owner.getName() : entry.getKey().toString())));
                    for (Minion minion : entry.getValue()) {
                        MinionType type = minion.getType();
                        String typeName = (type != null ? type.getDisplayName() : "UNKNOWN");
                        String entityStatus = ChatColor.translateAlternateColorCodes('&', minion.getEntity() != null && minion.getEntity().isValid() ? plugin.getGeneralSettings().getString("minion-debug-command-messages.list-entity-spawned", "&aSpawned") : plugin.getGeneralSettings().getString("minion-debug-command-messages.list-entity-not-spawned", "&cNot Spawned"));
                        player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-debug-command-messages.list-minion-format", "&7  - Type: %type_name%, Loc: %location%, Entity: %entity_status%"))
                                .replace("%type_name%", typeName)
                                .replace("%location%", formatLocation(minion.getLocation()))
                                .replace("%entity_status%", entityStatus));
                    }
                }
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-debug-command-messages.list-header", "&e----------------------"))); // Re-using header for footer
                return true;
            case "reload":
                minionManager.reloadMinions(); // Call the new reload method
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-debug-command-messages.reload-success", "&aMinion configurations reloaded.")));
                return true;
            default:
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-debug-command-messages.unknown-subcommand", "&cUnknown subcommand. Use /miniondebug for help.")));
                return true;
        }
    }

    private String formatLocation(Location loc) {
        if (loc == null) return "N/A";
        return String.format("W:%s, X:%.0f, Y:%.0f, Z:%.0f", loc.getWorld() != null ? loc.getWorld().getName() : "N/A", loc.getX(), loc.getY(), loc.getZ());
    }
}
