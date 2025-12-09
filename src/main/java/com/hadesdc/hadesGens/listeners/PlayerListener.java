package com.hadesdc.hadesGens.listeners;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.configuration.PlayerData;
import com.hadesdc.hadesGens.scoreboard.ScoreboardManager;
import com.hadesdc.hadesGens.skyblock.Island;
import org.bukkit.Bukkit;
import org.bukkit.WorldBorder;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class PlayerListener implements Listener {

    private final HadesGens plugin;
    private final PlayerData playerData;
    private final ScoreboardManager scoreboardManager;

    public PlayerListener(HadesGens plugin) {
        this.plugin = plugin;
        this.playerData = plugin.getPlayerData();
        this.scoreboardManager = plugin.getScoreboardManager();
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        // Reset scoreboard immediately on join to prevent duplicates
        player.setScoreboard(plugin.getServer().getScoreboardManager().getNewScoreboard());

        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            playerData.loadPlayerData(player);
            scoreboardManager.setScoreboard(player);

            // Set world border if player has an island
            Island island = plugin.getIslandManager().getIsland(player.getUniqueId());
            if (island != null) {
                WorldBorder border = Bukkit.createWorldBorder();
                border.setCenter(island.getHome());
                border.setSize(plugin.getGeneralSettings().getInt("island-settings.island-radius", 250) * 2);
                border.setWarningDistance(15);
                player.setWorldBorder(border);
            }
        }, 1L);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        playerData.savePlayerData(player);
        // Clean up data from memory
        plugin.getGenManager().clearPlayerGens(player.getUniqueId());
        plugin.getMobcoinManager().clearBalance(player.getUniqueId());
        // Reset scoreboard and world border
        player.setScoreboard(plugin.getServer().getScoreboardManager().getNewScoreboard());
        player.setWorldBorder(null);
    }
}
