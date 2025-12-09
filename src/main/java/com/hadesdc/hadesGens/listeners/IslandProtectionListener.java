package com.hadesdc.hadesGens.listeners;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.skyblock.Island;
import com.hadesdc.hadesGens.skyblock.IslandManager;
import com.hadesdc.hadesGens.skyblock.IslandPermission;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;

import java.util.UUID;

public class IslandProtectionListener implements Listener {

    private final HadesGens plugin;
    private final IslandManager islandManager;

    public IslandProtectionListener(HadesGens plugin) {
        this.plugin = plugin;
        this.islandManager = plugin.getIslandManager();
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (player.hasPermission("hadesgens.admin.bypass")) return;

        Island island = islandManager.getIslandAt(event.getBlock().getLocation());
        if (island != null && !island.hasPermission(player.getUniqueId(), IslandPermission.BREAK)) {
            event.setCancelled(true);
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("island-protection-listener-messages.no-break-permission", "&cYou do not have permission to break blocks on this island.")));
        }
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (player.hasPermission("hadesgens.admin.bypass")) return;

        Island island = islandManager.getIslandAt(event.getBlock().getLocation());
        if (island != null && !island.hasPermission(player.getUniqueId(), IslandPermission.BUILD)) {
            event.setCancelled(true);
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("island-protection-listener-messages.no-build-permission", "&cYou do not have permission to build on this island.")));
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (player.hasPermission("hadesgens.admin.bypass")) return;
        if (event.getClickedBlock() == null) return;

        Island island = islandManager.getIslandAt(event.getClickedBlock().getLocation());
        if (island != null && !island.hasPermission(player.getUniqueId(), IslandPermission.INTERACT)) {
            event.setCancelled(true);
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("island-protection-listener-messages.no-interact-permission", "&cYou do not have permission to interact with blocks on this island.")));
        }
    }
}
