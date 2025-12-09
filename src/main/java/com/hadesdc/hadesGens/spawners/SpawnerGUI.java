package com.hadesdc.hadesGens.spawners;

import com.hadesdc.hadesGens.HadesGens;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class SpawnerGUI {

    private final HadesGens plugin;
    private final SpawnerManager spawnerManager;
    private static final Map<Inventory, CreatureSpawner> openSpawnerGUIs = new HashMap<>();

    public SpawnerGUI(HadesGens plugin) {
        this.plugin = plugin;
        this.spawnerManager = plugin.getSpawnerManager();
    }

    public void openSpawnerGUI(Player player, CreatureSpawner spawner) {
        // Get spawner type from PDC first, fallback to block's type
        EntityType spawnerType = spawnerManager.getSpawnerTypeFromBlock(spawner);
        if (spawnerType == null) {
            spawnerType = spawner.getSpawnedType(); // Fallback to actual spawned type
            if (spawnerType == null) spawnerType = spawnerManager.getDefaultSpawnerType(); // Final fallback
        }
        String spawnerTypeName = spawnerType.name().replace("_", " ");

        String guiTitle = ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("gui-titles.spawner-gui", "&8Spawner: %spawner_type%"))
                .replace("%spawner_type%", spawnerTypeName);
        Inventory gui = Bukkit.createInventory(null, 27, guiTitle);

        ItemStack filler = createGuiItem("spawner-gui-items.filler-item");

        for (int i = 0; i < 27; i++) {
            if (i < 9 || i > 17) {
                gui.setItem(i, filler);
            }
        }

        ItemStack spawnerDisplay = createGuiItem("spawner-gui-items.spawner-display");
        ItemMeta spawnerMeta = spawnerDisplay.getItemMeta();
        if (spawnerMeta != null) {
            String displayName = ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("spawner-gui-items.spawner-display.display-name", "&e%spawner_type% Spawner"));
            spawnerMeta.setDisplayName(displayName.replace("%spawner_type%", spawnerTypeName));

            List<String> lore = plugin.getGeneralSettings().getStringList("spawner-gui-items.spawner-display.lore").stream()
                    .map(line -> ChatColor.translateAlternateColorCodes('&', line)
                            .replace("%current_stack%", String.valueOf(spawnerManager.getStackSize(spawner)))
                            .replace("%max_stack%", String.valueOf(spawnerManager.getMaxStackSize())))
                    .collect(Collectors.toList());
            spawnerMeta.setLore(lore);
            spawnerDisplay.setItemMeta(spawnerMeta);
        }
        gui.setItem(13, spawnerDisplay);

        // Fuel Slot
        long fuelTime = spawnerManager.getFuelTime(spawner);
        ItemStack fuelItem = new ItemStack(Material.valueOf(plugin.getGeneralSettings().getString("spawner_upgrades.fuel.item", "COAL_BLOCK")));
        ItemMeta fuelMeta = fuelItem.getItemMeta();
        if (fuelMeta != null) {
            fuelMeta.setDisplayName(ChatColor.GOLD + "Spawner Fuel");
            fuelMeta.setLore(Arrays.asList(
                    ChatColor.GRAY + "Time Remaining: " + ChatColor.YELLOW + formatFuelTime(fuelTime),
                    "",
                    ChatColor.GRAY + "Click with fuel to add more."
            ));
            fuelItem.setItemMeta(fuelMeta);
        }
        gui.setItem(4, fuelItem);


        gui.setItem(9, createButton("spawner-gui-items.remove-button", -64));
        gui.setItem(10, createButton("spawner-gui-items.remove-button", -32));
        gui.setItem(11, createButton("spawner-gui-items.remove-button", -10));
        gui.setItem(12, createButton("spawner-gui-items.remove-button", -1));

        gui.setItem(14, createButton("spawner-gui-items.add-button", 1));
        gui.setItem(15, createButton("spawner-gui-items.add-button", 10));
        gui.setItem(16, createButton("spawner-gui-items.add-button", 32));
        gui.setItem(17, createButton("spawner-gui-items.add-button", 64));

        // Add the upgrade button
        gui.setItem(22, createGuiItem("spawner-gui-items.upgrade-button"));

        player.openInventory(gui);
        openSpawnerGUIs.put(gui, spawner);
    }

    private String formatFuelTime(long totalSeconds) {
        if (totalSeconds <= 0) {
            return "0s";
        }
        long days = totalSeconds / 86400;
        long hours = (totalSeconds % 86400) / 3600;
        long minutes = ((totalSeconds % 86400) % 3600) / 60;
        long seconds = ((totalSeconds % 86400) % 3600) % 60;

        StringBuilder sb = new StringBuilder();
        if (days > 0) sb.append(days).append("d ");
        if (hours > 0) sb.append(hours).append("h ");
        if (minutes > 0) sb.append(minutes).append("m ");
        if (seconds > 0 || sb.length() == 0) sb.append(seconds).append("s");

        return sb.toString().trim();
    }

    private ItemStack createButton(String path, int amount) {
        ConfigurationSection section = plugin.getGeneralSettings().getConfigurationSection(path);
        if (section == null) {
            plugin.getLogger().warning("Missing configuration section for SpawnerGUI button: " + path);
            return new ItemStack(Material.BARRIER);
        }

        Material material = Material.matchMaterial(section.getString("material", "STONE"));
        if (material == null) {
            plugin.getLogger().warning("Invalid material for SpawnerGUI button at " + path + ". Using STONE.");
            material = Material.STONE;
        }

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        String displayName = ChatColor.translateAlternateColorCodes('&', section.getString("display-name", "Missing Name"))
                .replace("%amount%", String.valueOf(Math.abs(amount)));
        meta.setDisplayName(displayName);

        meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "spawner_change_amount"), PersistentDataType.INTEGER, amount);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createGuiItem(String path) {
        ConfigurationSection section = plugin.getGeneralSettings().getConfigurationSection(path);
        if (section == null) {
            plugin.getLogger().warning("Missing configuration section for SpawnerGUI item: " + path);
            return new ItemStack(Material.BARRIER); // Return a barrier as a fallback
        }

        Material material = Material.matchMaterial(section.getString("material", "STONE"));
        if (material == null) {
            plugin.getLogger().warning("Invalid material for SpawnerGUI item at " + path + ". Using STONE.");
            material = Material.STONE;
        }

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        String displayName = ChatColor.translateAlternateColorCodes('&', section.getString("display-name", "Missing Name"));
        meta.setDisplayName(displayName);

        List<String> lore = section.getStringList("lore").stream()
                .map(line -> ChatColor.translateAlternateColorCodes('&', line))
                .collect(Collectors.toList());
        meta.setLore(lore);

        item.setItemMeta(meta);
        return item;
    }

    public static CreatureSpawner getSpawnerFromGUI(Inventory gui) {
        return openSpawnerGUIs.get(gui);
    }

    public static void removeSpawnerGUI(Inventory gui) {
        openSpawnerGUIs.remove(gui);
    }
}
