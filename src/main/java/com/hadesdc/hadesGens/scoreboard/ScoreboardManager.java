package com.hadesdc.hadesGens.scoreboard;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.gens.Gen;
import com.hadesdc.hadesGens.gens.GenManager;
import com.hadesdc.hadesGens.mobcoins.MobcoinManager;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.*;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ScoreboardManager {

    private final HadesGens plugin;
    private final GenManager genManager;
    private final MobcoinManager mobcoinManager;
    private final Economy econ;
    private final DecimalFormat formatter = new DecimalFormat("#,###.00");

    public ScoreboardManager(HadesGens plugin) {
        this.plugin = plugin;
        this.genManager = plugin.getGenManager();
        this.mobcoinManager = plugin.getMobcoinManager();
        this.econ = HadesGens.getEconomy();
        startUpdating();
    }

    public void setScoreboard(Player player) {
        Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective objective = board.registerNewObjective("hadesgens", "dummy", ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("scoreboard.title", "&e&lHADES GENS")));
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        player.setScoreboard(board);
        updateScoreboard(player); // Initial update
    }

    private void updateScoreboard(Player player) {
        Scoreboard board = player.getScoreboard();
        Objective objective = board.getObjective("hadesgens");

        if (objective == null) { // Re-create if somehow missing
            setScoreboard(player);
            return;
        }

        // Clear old scores to prevent ghost lines
        for (String entry : board.getEntries()) {
            board.resetScores(entry);
        }

        List<String> lines = new ArrayList<>();
        List<String> configLines = plugin.getGeneralSettings().getStringList("scoreboard.lines");

        for (String line : configLines) {
            if (line.contains("%generators%")) {
                // Add generator lines if the player has any
                Map<Gen, Integer> playerGens = genManager.getPlayerGens(player.getUniqueId());
                if (!playerGens.isEmpty()) {
                    lines.add(ChatColor.translateAlternateColorCodes('&', "&fGenerators:"));
                    playerGens.forEach((gen, count) -> {
                        lines.add(ChatColor.GRAY + " " + gen.getName() + ": " + ChatColor.AQUA + count);
                    });
                }
            } else {
                lines.add(line);
            }
        }

        // Apply placeholders and set scores
        int score = lines.size();
        for (String line : lines) {
            String processedLine = ChatColor.translateAlternateColorCodes('&', line)
                    .replace("%balance%", formatter.format(econ.getBalance(player)))
                    .replace("%mobcoins%", formatter.format(mobcoinManager.getBalance(player.getUniqueId())))
                    .replace("%online_players%", String.valueOf(Bukkit.getOnlinePlayers().size()));
            
            // Ensure each entry is unique to prevent conflicts
            String entry = getUniqueEntry(score, processedLine);
            objective.getScore(entry).setScore(score--);
        }
    }

    private String getUniqueEntry(int score, String line) {
        // A simple way to ensure uniqueness is to use ChatColors based on the score
        // This prevents lines with identical text from overwriting each other.
        return ChatColor.values()[score % ChatColor.values().length].toString() + ChatColor.RESET + line;
    }


    private void startUpdating() {
        long updateInterval = plugin.getGeneralSettings().getLong("scoreboard.update-interval-ticks", 20L);
        new BukkitRunnable() {
            @Override
            public void run() {
                if (econ == null) {
                    return;
                }
                for (Player player : Bukkit.getOnlinePlayers()) {
                    updateScoreboard(player);
                }
            }
        }.runTaskTimer(plugin, 0L, updateInterval);
    }
}
