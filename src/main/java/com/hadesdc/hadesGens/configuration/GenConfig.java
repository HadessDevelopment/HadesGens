package com.hadesdc.hadesGens.configuration;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.gens.Gen;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;

public class GenConfig {

    private HadesGens plugin;

    public GenConfig(HadesGens plugin) {
        this.plugin = plugin;
    }

    public List<Gen> loadGens() {
        List<Gen> gens = new ArrayList<>();
        File genConfigFile = new File(plugin.getDataFolder(), "generators/config.yml");
        if (!genConfigFile.exists()) {
            plugin.saveResource("generators/config.yml", false);
        }
        FileConfiguration config = YamlConfiguration.loadConfiguration(genConfigFile);

        ConfigurationSection genSection = config.getConfigurationSection("gens");
        if (genSection != null) {
            for (String key : genSection.getKeys(false)) {
                String name = genSection.getString(key + ".name");
                Material material = null;
                try {
                    material = Material.valueOf(genSection.getString(key + ".material"));
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().log(Level.WARNING, "Invalid material for generator '" + key + "': " + genSection.getString(key + ".material") + ". Skipping this generator.", e);
                    continue; // Skip this generator if material is invalid
                }
                double productionRate = genSection.getDouble(key + ".productionRate");
                double cost = genSection.getDouble(key + ".cost");
                gens.add(new Gen(name, material, productionRate, cost));
            }
        }
        return gens;
    }
}
