package com.hadesdc.hadesGens.commands;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.skyblock.Island;
import com.hadesdc.hadesGens.skyblock.IslandGUI;
import com.hadesdc.hadesGens.skyblock.IslandInvitationManager;
import com.hadesdc.hadesGens.skyblock.IslandLevelManager;
import com.hadesdc.hadesGens.skyblock.IslandManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.WorldBorder;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;

public class IslandCommand implements CommandExecutor {

    private final HadesGens plugin;
    private final IslandManager islandManager;
    private final IslandLevelManager islandLevelManager;
    private final IslandInvitationManager islandInvitationManager;
    private final IslandGUI islandGUI;
    private final int islandRadius;

    public IslandCommand(HadesGens plugin) {
        this.plugin = plugin;
        this.islandManager = plugin.getIslandManager();
        this.islandLevelManager = plugin.getIslandLevelManager();
        this.islandInvitationManager = plugin.getIslandInvitationManager();
        this.islandGUI = new IslandGUI(plugin);
        this.islandRadius = plugin.getGeneralSettings().getInt("island-settings.island-radius", 250);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (plugin.isDebugMode()) {
            plugin.getLogger().info("DEBUG: IslandCommand executed by " + sender.getName() + " with args: " + String.join(" ", args));
        }

        if (!(sender instanceof Player)) {
            sender.sendMessage("This command can only be run by a player.");
            return true;
        }

        Player player = (Player) sender;
        Island playerIsland = islandManager.getIsland(player.getUniqueId());

        if (args.length == 0) {
            if (plugin.isDebugMode()) {
                plugin.getLogger().info("DEBUG: Opening IslandGUI for " + player.getName());
            }
            islandGUI.openIslandGUI(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "create":
                if (playerIsland == null) {
                    Island newIsland = islandManager.createNewIsland(player.getUniqueId());
                    if (newIsland != null) {
                        player.teleport(newIsland.getHome());
                        setPlayerWorldBorder(player, newIsland);
                        player.sendMessage(ChatColor.GREEN + "Your island has been created!");
                    } else {
                        player.sendMessage(ChatColor.RED + "Could not create your island. Please contact an administrator.");
                    }
                } else {
                    player.sendMessage(ChatColor.RED + "You already have an island!");
                }
                break;
            case "level":
                if (playerIsland != null) {
                    int level = islandLevelManager.calculateIslandLevel(playerIsland.getHome(), islandRadius);
                    playerIsland.setLevel(level);
                    player.sendMessage(ChatColor.GREEN + "Your island level is: " + ChatColor.AQUA + level);
                } else {
                    player.sendMessage(ChatColor.RED + "You don't have an island yet! Use /island create");
                }
                break;
            case "top":
                player.sendMessage(ChatColor.YELLOW + "--- Top Islands ---");
                Map<UUID, Integer> topIslands = islandLevelManager.getTopIslands(10);
                if (topIslands.isEmpty()) {
                    player.sendMessage(ChatColor.GRAY + "No islands found yet!");
                } else {
                    int rank = 1;
                    for (Map.Entry<UUID, Integer> entry : topIslands.entrySet()) {
                        OfflinePlayer ownerOfflinePlayer = Bukkit.getOfflinePlayer(entry.getKey());
                        String ownerName = ownerOfflinePlayer.getName() != null ? ownerOfflinePlayer.getName() : "Unknown Player";
                        player.sendMessage(ChatColor.GOLD + "" + rank + ". " + ChatColor.AQUA + ownerName + " - " + ChatColor.GREEN + "Level " + entry.getValue());
                        rank++;
                    }
                }
                player.sendMessage(ChatColor.YELLOW + "-------------------");
                break;
            case "visit":
                if (args.length != 2) {
                    player.sendMessage(ChatColor.RED + "Usage: /island visit <player>");
                    return true;
                }
                OfflinePlayer targetOfflinePlayer = Bukkit.getOfflinePlayer(args[1]);
                if (targetOfflinePlayer == null || targetOfflinePlayer.getUniqueId() == null) {
                    player.sendMessage(ChatColor.RED + "Player '" + args[1] + "' not found.");
                    return true;
                }
                Island islandToVisit = islandManager.getIsland(targetOfflinePlayer.getUniqueId());
                if (islandToVisit != null) {
                    player.teleport(islandToVisit.getHome());
                    setPlayerWorldBorder(player, islandToVisit);
                    player.sendMessage(ChatColor.GREEN + "Teleported to " + targetOfflinePlayer.getName() + "'s island.");
                } else {
                    player.sendMessage(ChatColor.RED + "That player does not have an island.");
                }
                break;
            case "leave":
                player.setWorldBorder(null); // Reset to default world border
                player.sendMessage(ChatColor.GREEN + "You have left the island and your border has been reset.");
                break;
            case "invite":
                if (args.length != 2) {
                    player.sendMessage(ChatColor.RED + "Usage: /island invite <player>");
                    return true;
                }
                Player invitedPlayer = Bukkit.getPlayer(args[1]);
                if (invitedPlayer == null) {
                    player.sendMessage(ChatColor.RED + "Player '" + args[1] + "' not found or is offline.");
                    return true;
                }
                islandManager.invitePlayer(player, invitedPlayer);
                break;
            case "accept":
                Island invitedIsland = islandInvitationManager.getInvitation(player);
                if (invitedIsland != null) {
                    invitedIsland.addMember(player.getUniqueId());
                    islandInvitationManager.removeInvitation(player);
                    player.sendMessage(ChatColor.GREEN + "You have joined the island!");
                } else {
                    player.sendMessage(ChatColor.RED + "You do not have any pending island invitations.");
                }
                break;
            case "deny":
                Island deniedIsland = islandInvitationManager.getInvitation(player);
                if (deniedIsland != null) {
                    islandInvitationManager.removeInvitation(player);
                    player.sendMessage(ChatColor.GREEN + "You have denied the island invitation.");
                } else {
                    player.sendMessage(ChatColor.RED + "You do not have any pending island invitations.");
                }
                break;
            case "kick":
                if (args.length != 2) {
                    player.sendMessage(ChatColor.RED + "Usage: /island kick <player>");
                    return true;
                }
                OfflinePlayer kickedOfflinePlayer = Bukkit.getOfflinePlayer(args[1]);
                if (kickedOfflinePlayer == null || kickedOfflinePlayer.getUniqueId() == null) {
                    player.sendMessage(ChatColor.RED + "Player '" + args[1] + "' not found.");
                    return true;
                }
                islandManager.kickPlayer(player, kickedOfflinePlayer);
                break;
            default:
                player.sendMessage(ChatColor.RED + "Unknown command. Usage: /island [create|level|top|visit|leave|invite|accept|deny|kick]");
                break;
        }
        return true;
    }

    private void setPlayerWorldBorder(Player player, Island island) {
        WorldBorder border = Bukkit.createWorldBorder();
        border.setCenter(island.getHome());
        border.setSize(islandRadius * 2); // Set diameter
        border.setWarningDistance(15);
        player.setWorldBorder(border);
    }
}
