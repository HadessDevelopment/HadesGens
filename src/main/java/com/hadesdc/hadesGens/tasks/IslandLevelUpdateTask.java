package com.hadesdc.hadesGens.tasks;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.skyblock.Island;
import com.hadesdc.hadesGens.skyblock.IslandLevelManager;
import com.hadesdc.hadesGens.skyblock.IslandManager;
import org.bukkit.scheduler.BukkitRunnable;

public class IslandLevelUpdateTask extends BukkitRunnable {

    private final IslandManager islandManager;
    private final IslandLevelManager islandLevelManager;
    private final int islandLevelCalculationRadius;

    public IslandLevelUpdateTask(HadesGens plugin) {
        this.islandManager = plugin.getIslandManager();
        this.islandLevelManager = plugin.getIslandLevelManager();
        this.islandLevelCalculationRadius = plugin.getGeneralSettings().getInt("settings.island-level-calculation-radius", 50);
    }

    @Override
    public void run() {
        for (Island island : islandManager.getIslands().values()) {
            // Use the configurable radius for island level calculation
            int level = islandLevelManager.calculateIslandLevel(island.getHome(), islandLevelCalculationRadius);
            island.setLevel(level);
            islandLevelManager.setIslandLevel(island.getOwner(), level);
        }
    }
}
