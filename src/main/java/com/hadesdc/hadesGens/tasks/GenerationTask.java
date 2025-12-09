package com.hadesdc.hadesGens.tasks;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.gens.Gen;
import com.hadesdc.hadesGens.gens.GenManager;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Map;

public class GenerationTask extends BukkitRunnable {

    private final GenManager genManager;
    private final Economy econ;

    public GenerationTask(HadesGens plugin) {
        this.genManager = plugin.getGenManager();
        this.econ = HadesGens.getEconomy();
    }

    @Override
    public void run() {
        // Ensure economy is available before proceeding
        if (econ == null) {
            // Log a warning if economy is not available, though plugin should disable if Vault is missing
            // plugin.getLogger().warning("Economy provider not found, GenerationTask cannot run.");
            return;
        }

        // Iterate through all online players
        for (Player player : Bukkit.getOnlinePlayers()) {
            Map<Gen, Integer> playerGens = genManager.getPlayerGens(player.getUniqueId());

            // If the player has no generators, skip them
            if (playerGens.isEmpty()) {
                continue;
            }

            // Calculate the total income per second from all generators
            double totalIncome = 0;
            for (Map.Entry<Gen, Integer> entry : playerGens.entrySet()) {
                Gen gen = entry.getKey();
                int count = entry.getValue();
                totalIncome += gen.getProductionRate() * count;
            }

            // Deposit the calculated income into the player's account
            if (totalIncome > 0) {
                econ.depositPlayer(player, totalIncome);
                // Optionally, send the player a message on their action bar
                // player.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(ChatColor.GREEN + "+ $" + String.format("%.2f", totalIncome)));
            }
        }
    }
}
