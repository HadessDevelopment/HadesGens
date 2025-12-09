package com.hadesdc.hadesGens.listeners;

import com.hadesdc.hadesGens.HadesGens;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockFormEvent;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

public class OreGeneratorListener implements Listener {

    private final HadesGens plugin;
    private final Random random = new Random();
    private final Map<Material, Double> generationChances = new LinkedHashMap<>();

    public OreGeneratorListener(HadesGens plugin) {
        this.plugin = plugin;
        loadChances();
    }

    public void loadChances() {
        File configFile = new File(plugin.getDataFolder(), "oregenerator/Generator_Chances.yml");
        if (!configFile.exists()) {
            plugin.saveResource("oregenerator/Generator_Chances.yml", false);
        }
        FileConfiguration config = YamlConfiguration.loadConfiguration(configFile);

        generationChances.clear();
        ConfigurationSection chancesSection = config.getConfigurationSection("generation-chances");
        if (chancesSection != null) {
            for (String materialName : chancesSection.getKeys(false)) {
                try {
                    Material material = Material.valueOf(materialName.toUpperCase());
                    double chance = chancesSection.getDouble(materialName);
                    generationChances.put(material, chance);
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Invalid material in Generator_Chances.yml: " + materialName);
                }
            }
        }
    }

    @EventHandler
    public void onBlockForm(BlockFormEvent event) {
        if (event.getNewState().getType() != Material.COBBLESTONE) {
            return;
        }

        double chance = random.nextDouble();

        for (Map.Entry<Material, Double> entry : generationChances.entrySet()) {
            if (chance < entry.getValue()) {
                Material newMaterial = entry.getKey();
                
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    event.getBlock().setType(newMaterial);
                });
                
                return;
            }
        }
    }
}
