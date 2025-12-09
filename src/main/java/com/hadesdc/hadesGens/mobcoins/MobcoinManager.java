package com.hadesdc.hadesGens.mobcoins;

import com.hadesdc.hadesGens.HadesGens;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class MobcoinManager {

    private final HadesGens plugin;
    // We will store mobcoin balances in memory for now.
    // This will be saved with the player's generator data.
    private final Map<UUID, Double> mobcoinBalances = new HashMap<>();

    public MobcoinManager(HadesGens plugin) {
        this.plugin = plugin;
    }

    public double getBalance(UUID playerUUID) {
        return mobcoinBalances.getOrDefault(playerUUID, 0.0);
    }

    public void setBalance(UUID playerUUID, double balance) {
        mobcoinBalances.put(playerUUID, balance);
    }

    public void addMobcoins(UUID playerUUID, double amount) {
        mobcoinBalances.merge(playerUUID, amount, Double::sum);
    }

    public boolean takeMobcoins(UUID playerUUID, double amount) {
        double currentBalance = getBalance(playerUUID);
        if (currentBalance >= amount) {
            mobcoinBalances.put(playerUUID, currentBalance - amount);
            return true;
        }
        return false;
    }

    public void clearBalance(UUID playerUUID) {
        mobcoinBalances.remove(playerUUID);
    }

    public void reloadMobcoins() {
        // This method is a placeholder for now.
        // In a more complex system, this might reload mobcoin drop rates or other settings.
        // For now, it just confirms the reload was called.
        plugin.getLogger().info("MobcoinManager reloaded.");
    }
}
