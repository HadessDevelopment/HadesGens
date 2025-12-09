package com.hadesdc.hadesGens.skyblock;

import com.hadesdc.hadesGens.HadesGens;
import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.WorldEditException;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormat;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormats;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardReader;
import com.sk89q.worldedit.function.operation.Operation;
import com.sk89q.worldedit.function.operation.Operations;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.session.ClipboardHolder;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.stream.Collectors;

public class IslandManager {

    private final HadesGens plugin;
    private final Map<UUID, Island> islands = new HashMap<>();
    private int nextIslandX = 0;
    private int nextIslandZ = 0;
    private final int islandSpacing;
    private final int islandRadius;
    private final String worldName;

    private File islandsFile;
    private FileConfiguration islandsConfig;

    private File schematicConfigFile;
    private FileConfiguration schematicConfig;

    private WorldEdit worldEdit;

    public IslandManager(HadesGens plugin) {
        this.plugin = plugin;
        this.islandSpacing = plugin.getGeneralSettings().getInt("island-settings.island-spacing", 1000);
        this.islandRadius = plugin.getGeneralSettings().getInt("island-settings.island-radius", 250);
        this.worldName = plugin.getGeneralSettings().getString("island-settings.island-world-name", "skyblock_islands");
        setupIslandsFile();
        loadIslands();
        setupSchematicConfig();
        saveDefaultSchematics();
        
        // Get WorldEdit instance
        if (Bukkit.getPluginManager().getPlugin("WorldEdit") != null) {
            worldEdit = WorldEdit.getInstance();
        } else {
            plugin.getLogger().severe("WorldEdit plugin not found! Advanced island generation will not work.");
        }
    }

    private void setupIslandsFile() {
        islandsFile = new File(plugin.getDataFolder(), "islands.yml");
        if (!islandsFile.exists()) {
            try {
                islandsFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Could not create islands.yml", e);
            }
        }
        islandsConfig = YamlConfiguration.loadConfiguration(islandsFile);
    }

    private void setupSchematicConfig() {
        schematicConfigFile = new File(plugin.getDataFolder(), "islands/schematics.yml");
        if (!schematicConfigFile.exists()) {
            plugin.saveResource("islands/schematics.yml", false);
        }
        schematicConfig = YamlConfiguration.loadConfiguration(schematicConfigFile);
    }

    private void saveDefaultSchematics() {
        File schematicsDir = new File(plugin.getDataFolder(), "islands/schematics");
        if (!schematicsDir.exists()) {
            schematicsDir.mkdirs();
        }
        plugin.saveResource("islands/schematics/default_island.schem", false);
    }

    public void saveIslands() {
        islandsConfig.set("islands", null); // Clear previous data
        islandsConfig.set("next-island-x", nextIslandX);
        islandsConfig.set("next-island-z", nextIslandZ);
        
        ConfigurationSection islandsSection = islandsConfig.createSection("islands");
        for (Map.Entry<UUID, Island> entry : islands.entrySet()) {
            UUID ownerUUID = entry.getKey();
            Island island = entry.getValue();

            ConfigurationSection islandSection = islandsSection.createSection(ownerUUID.toString());
            islandSection.set("home", island.getHome());
            islandSection.set("level", island.getLevel());
            islandSection.set("members", island.getMembers().stream().map(UUID::toString).collect(Collectors.toList()));
            
            // Save permissions
            ConfigurationSection permSection = islandSection.createSection("permissions");
            island.getMemberPermissions().forEach((perm, value) -> permSection.set(perm.name(), value));
        }
        try {
            islandsConfig.save(islandsFile);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save islands.yml", e);
        }
    }

    public void loadIslands() {
        islands.clear();
        islandsConfig = YamlConfiguration.loadConfiguration(islandsFile); // Reload config

        nextIslandX = islandsConfig.getInt("next-island-x", 0);
        nextIslandZ = islandsConfig.getInt("next-island-z", 0);

        ConfigurationSection islandsSection = islandsConfig.getConfigurationSection("islands");
        if (islandsSection != null) {
            for (String ownerUUIDString : islandsSection.getKeys(false)) {
                try {
                    UUID ownerUUID = UUID.fromString(ownerUUIDString);
                    ConfigurationSection islandSection = islandsSection.getConfigurationSection(ownerUUIDString);

                    Location home = islandSection.getLocation("home");
                    int level = islandSection.getInt("level", 0);
                    List<String> memberUUIDStrings = islandSection.getStringList("members");

                    if (home == null) {
                        plugin.getLogger().warning("Skipping island for " + ownerUUIDString + " due to missing home location.");
                        continue;
                    }

                    Island island = new Island(ownerUUID, home);
                    island.setLevel(level);
                    memberUUIDStrings.forEach(uuidStr -> {
                        try {
                            island.addMember(UUID.fromString(uuidStr));
                        } catch (IllegalArgumentException e) {
                            plugin.getLogger().warning("Invalid member UUID found for island " + ownerUUIDString + ": " + uuidStr);
                        }
                    });

                    // Load permissions
                    ConfigurationSection permSection = islandSection.getConfigurationSection("permissions");
                    if (permSection != null) {
                        for (String permName : permSection.getKeys(false)) {
                            try {
                                IslandPermission perm = IslandPermission.valueOf(permName);
                                boolean value = permSection.getBoolean(permName);
                                island.setPermission(perm, value);
                            } catch (IllegalArgumentException e) {
                                plugin.getLogger().warning("Invalid IslandPermission found for island " + ownerUUIDString + ": " + permName);
                            }
                        }
                    }

                    islands.put(ownerUUID, island);
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().log(Level.SEVERE, "Failed to load island for " + ownerUUIDString + " due to invalid UUID format: " + e.getMessage(), e);
                } catch (Exception e) {
                    plugin.getLogger().log(Level.SEVERE, "An unexpected error occurred while loading island for " + ownerUUIDString + ": " + e.getMessage(), e);
                }
            }
        }
    }

    public Island getIsland(UUID owner) {
        return islands.get(owner);
    }

    public Map<UUID, Island> getIslands() {
        return Collections.unmodifiableMap(islands);
    }

    public Island getIslandAt(Location location) {
        for (Island island : islands.values()) {
            if (location.getWorld().equals(island.getHome().getWorld())) {
                double distance = location.distance(island.getHome());
                if (distance <= islandRadius) { // Use configurable radius
                    return island;
                }
            }
        }
        return null;
    }

    public Island createNewIsland(UUID owner) {
        World islandWorld = Bukkit.getWorld(worldName); // Use configurable world name
        if (islandWorld == null) {
            plugin.getLogger().severe("Skyblock world '" + worldName + "' not found!");
            return null;
        }

        Location islandHome = new Location(islandWorld, nextIslandX, 70, nextIslandZ);
        
        // Use schematic generation instead of simple block placement
        String schematicName = plugin.getGeneralSettings().getString("island-settings.default-schematic", "default_island");
        if (!pasteSchematic(islandHome, schematicName)) {
            plugin.getLogger().severe("Failed to paste schematic '" + schematicName + "' for new island at " + islandHome.toVector());
            // Fallback to simple generation if schematic fails
            generateSimpleIsland(islandHome);
        }

        nextIslandX += islandSpacing; // Use configurable spacing
        if (nextIslandX > islandSpacing * 10) { // Simple logic to move to next row
            nextIslandX = 0;
            nextIslandZ += islandSpacing; // Use configurable spacing
        }

        Island island = new Island(owner, islandHome);
        islands.put(owner, island);
        saveIslands(); // Save after creating a new island
        return island;
    }

    private boolean pasteSchematic(Location pasteLocation, String schematicId) {
        if (worldEdit == null) {
            plugin.getLogger().severe("WorldEdit is not enabled. Cannot paste schematic.");
            return false;
        }

        ConfigurationSection schematicSection = schematicConfig.getConfigurationSection("schematics." + schematicId);
        if (schematicSection == null) {
            plugin.getLogger().warning("Schematic ID '" + schematicId + "' not found in islands/schematics.yml.");
            return false;
        }

        String filename = schematicSection.getString("filename");
        int offsetX = schematicSection.getInt("offset_x", 0);
        int offsetY = schematicSection.getInt("offset_y", 0);
        int offsetZ = schematicSection.getInt("offset_z", 0);

        // Correctly get the schematics directory from your plugin's data folder
        File schematicsDir = new File(plugin.getDataFolder(), "islands/schematics");
        if (!schematicsDir.exists()) {
            schematicsDir.mkdirs(); // Ensure the directory exists
        }
        File schematicFile = new File(schematicsDir, filename);

        if (!schematicFile.exists()) {
            plugin.getLogger().severe("Schematic file not found: " + schematicFile.getAbsolutePath());
            return false;
        }

        ClipboardFormat format = ClipboardFormats.findByFile(schematicFile);
        if (format == null) {
            plugin.getLogger().severe("Unknown schematic format for file: " + schematicFile.getName());
            return false;
        }

        try (ClipboardReader reader = format.getReader(new FileInputStream(schematicFile))) {
            Clipboard clipboard = reader.read();
            
            com.sk89q.worldedit.world.World weWorld = BukkitAdapter.adapt(pasteLocation.getWorld());
            if (weWorld == null) {
                plugin.getLogger().severe("WorldEdit could not adapt Bukkit World for schematic pasting.");
                return false;
            }

            try (EditSession editSession = worldEdit.newEditSessionBuilder().world(weWorld).build()) {
                Operation operation = new ClipboardHolder(clipboard)
                        .createPaste(editSession)
                        .to(BlockVector3.at(pasteLocation.getX() + offsetX, pasteLocation.getY() + offsetY, pasteLocation.getZ() + offsetZ))
                        .ignoreAirBlocks(false) // Paste air blocks too
                        .build();
                Operations.complete(operation);
                plugin.getLogger().info("Successfully pasted schematic '" + schematicId + "' at " + pasteLocation.toVector());
                return true;
            } catch (WorldEditException e) {
                plugin.getLogger().log(Level.SEVERE, "WorldEdit error pasting schematic '" + schematicId + "': " + e.getMessage(), e);
                return false;
            }
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "IO error reading schematic file '" + schematicFile.getName() + "': " + e.getMessage(), e);
            return false;
        }
    }

    // Fallback for when schematic generation fails
    private void generateSimpleIsland(Location center) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                center.clone().add(x, -1, z).getBlock().setType(Material.DIRT);
                center.clone().add(x, 0, z).getBlock().setType(Material.GRASS_BLOCK);
            }
        }
        center.clone().add(0, 1, 0).getBlock().setType(Material.OAK_LOG);
        center.clone().add(0, 2, 0).getBlock().setType(Material.OAK_LOG);
        center.clone().add(0, 3, 0).getBlock().setType(Material.OAK_LEAVES);
    }

    public void clearPlayerIsland(UUID owner) {
        islands.remove(owner);
        saveIslands(); // Save after removing an island
    }

    public void invitePlayer(Player inviter, Player invited) {
        Island island = getIsland(inviter.getUniqueId());
        if (island == null) {
            inviter.sendMessage(ChatColor.RED + "You don't have an island to invite players to!");
            return;
        }
        if (!island.getOwner().equals(inviter.getUniqueId())) {
            inviter.sendMessage(ChatColor.RED + "Only the island owner can invite members.");
            return;
        }
        if (island.isMember(invited.getUniqueId())) {
            inviter.sendMessage(ChatColor.RED + invited.getName() + " is already a member of your island.");
            return;
        }

        plugin.getIslandInvitationManager().addInvitation(invited, island);
        inviter.sendMessage(ChatColor.GREEN + "Invited " + invited.getName() + " to your island.");
        invited.sendMessage(ChatColor.GREEN + "You have been invited to " + inviter.getName() + "'s island. Use /island accept to join.");
    }

    public void kickPlayer(Player owner, OfflinePlayer kicked) {
        Island island = getIsland(owner.getUniqueId());
        if (island == null) {
            owner.sendMessage(ChatColor.RED + "You don't have an island to kick players from!");
            return;
        }
        if (!island.getOwner().equals(owner.getUniqueId())) {
            owner.sendMessage(ChatColor.RED + "Only the island owner can kick members.");
            return;
        }
        if (kicked.getUniqueId().equals(owner.getUniqueId())) {
            owner.sendMessage(ChatColor.RED + "You cannot kick yourself (the owner).");
            return;
        }
        if (!island.getMembers().contains(kicked.getUniqueId())) {
            owner.sendMessage(ChatColor.RED + kicked.getName() + " is not a member of your island.");
            return;
        }

        island.removeMember(kicked.getUniqueId());
        owner.sendMessage(ChatColor.GREEN + "Kicked " + kicked.getName() + " from your island.");
    }
}
