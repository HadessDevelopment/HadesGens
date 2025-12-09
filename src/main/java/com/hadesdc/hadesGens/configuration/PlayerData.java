package com.hadesdc.hadesGens.configuration;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.gens.Gen;
import com.hadesdc.hadesGens.gens.GenManager;
import com.hadesdc.hadesGens.minions.Minion;
import com.hadesdc.hadesGens.minions.MinionManager;
import com.hadesdc.hadesGens.minions.MinionType;
import com.hadesdc.hadesGens.mobcoins.MobcoinManager;
import com.hadesdc.hadesGens.skyblock.Island;
import com.hadesdc.hadesGens.skyblock.IslandLevelManager;
import com.hadesdc.hadesGens.skyblock.IslandManager;
import com.hadesdc.hadesGens.skyblock.IslandPermission;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.stream.Collectors;

public class PlayerData {

    private final HadesGens plugin;
    private final GenManager genManager;
    private final MobcoinManager mobcoinManager;
    private final IslandManager islandManager;
    private final IslandLevelManager islandLevelManager;
    private final MinionManager minionManager;
    private final File dataFolder;

    public PlayerData(HadesGens plugin) {
        this.plugin = plugin;
        this.genManager = plugin.getGenManager();
        this.mobcoinManager = plugin.getMobcoinManager();
        this.islandManager = plugin.getIslandManager();
        this.islandLevelManager = plugin.getIslandLevelManager();
        this.minionManager = plugin.getMinionManager();
        this.dataFolder = new File(plugin.getDataFolder(), "playerdata");
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }
    }

    public void loadPlayerData(Player player) {
        UUID playerUUID = player.getUniqueId();
        File playerFile = new File(dataFolder, playerUUID.toString() + ".yml");
        if (!playerFile.exists()) return;

        FileConfiguration playerConfig = YamlConfiguration.loadConfiguration(playerFile);

        // Load Gens
        ConfigurationSection gensSection = playerConfig.getConfigurationSection("gens");
        if (gensSection != null) {
            Map<Gen, Integer> playerGens = new HashMap<>();
            for (String genName : gensSection.getKeys(false)) {
                Gen gen = genManager.getGenByName(genName);
                if (gen != null) {
                    playerGens.put(gen, gensSection.getInt(genName));
                }
            }
            genManager.setPlayerGens(playerUUID, playerGens);
        }

        // Load Mobcoins
        mobcoinManager.setBalance(playerUUID, playerConfig.getDouble("mobcoins", 0.0));

        // Island and Minion data are now loaded by their respective managers (IslandManager, MinionManager)
        // PlayerData only needs to ensure the player has an island if they don't already.
        if (islandManager.getIsland(playerUUID) == null && playerConfig.contains("island.home")) {
            // This case should ideally not happen if IslandManager loads all islands on startup.
            // However, as a fallback, if a player's data file indicates they should have an island
            // but IslandManager doesn't have it, we can create a new one for them.
            // The actual island data (members, permissions, level) is managed by IslandManager.
            plugin.getLogger().warning("Island for " + player.getName() + " found in playerdata.yml but not in IslandManager. Creating a new island for them.");
            islandManager.createNewIsland(playerUUID);
        }

        plugin.getLogger().info("Loaded data for " + player.getName());
    }

    public void savePlayerData(Player player) {
        UUID playerUUID = player.getUniqueId();
        File playerFile = new File(dataFolder, playerUUID.toString() + ".yml");
        FileConfiguration playerConfig = new YamlConfiguration();

        // Save Gens
        Map<Gen, Integer> playerGens = genManager.getPlayerGens(playerUUID);
        if (!playerGens.isEmpty()) {
            ConfigurationSection gensSection = playerConfig.createSection("gens");
            for (Map.Entry<Gen, Integer> entry : playerGens.entrySet()) {
                gensSection.set(entry.getKey().getName(), entry.getValue());
            }
        }

        // Save Mobcoins
        double mobcoins = mobcoinManager.getBalance(playerUUID);
        if (mobcoins > 0) {
            playerConfig.set("mobcoins", mobcoins);
        }

        // Island and Minion data are now saved by their respective managers (IslandManager, MinionManager)
        // PlayerData no longer needs to save this information.
        // However, we might want to save a flag if a player has an island, for example.
        if (islandManager.getIsland(playerUUID) != null) {
            playerConfig.set("hasIsland", true); // Simple flag to indicate player has an island
        }


        try {
            if (!playerConfig.getKeys(false).isEmpty()) {
                playerConfig.save(playerFile);
            } else if (playerFile.exists()) {
                playerFile.delete(); // Delete empty player data files
            }
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save data for " + player.getName(), e);
        }
    }
}
