package com.hadesdc.hadesGens;

import com.hadesdc.hadesGens.commands.*;
import com.hadesdc.hadesGens.configuration.GenConfig;
import com.hadesdc.hadesGens.configuration.PlayerData;
import com.hadesdc.hadesGens.gens.GenManager;
import com.hadesdc.hadesGens.gui.GenGUI;
import com.hadesdc.hadesGens.island.upgrades.IslandUpgradeManager;
import com.hadesdc.hadesGens.items.CustomItemManager;
import com.hadesdc.hadesGens.listeners.*;
import com.hadesdc.hadesGens.minions.MinionManager;
import com.hadesdc.hadesGens.mobcoins.MobcoinManager;
import com.hadesdc.hadesGens.mobcoins.shop.MobcoinEnchantGUI;
import com.hadesdc.hadesGens.mobcoins.shop.MobcoinEnchantListener;
import com.hadesdc.hadesGens.mobcoins.shop.MobcoinShopGUI;
import com.hadesdc.hadesGens.mobcoins.shop.MobcoinShopListener;
import com.hadesdc.hadesGens.mobcoins.shop.MobcoinShopManager;
import com.hadesdc.hadesGens.mobcoins.shop.MobcoinUpgradeGUI;
import com.hadesdc.hadesGens.playershops.PlayerShopGUI;
import com.hadesdc.hadesGens.playershops.PlayerShopManager;
import com.hadesdc.hadesGens.scoreboard.ScoreboardManager;
import com.hadesdc.hadesGens.skyblock.IslandGUI;
import com.hadesdc.hadesGens.skyblock.IslandInvitationManager;
import com.hadesdc.hadesGens.skyblock.IslandLevelManager;
import com.hadesdc.hadesGens.skyblock.IslandManager;
import com.hadesdc.hadesGens.spawners.SpawnerManager;
import com.hadesdc.hadesGens.tasks.GenerationTask;
import com.hadesdc.hadesGens.tasks.IslandLevelUpdateTask;
import com.hadesdc.hadesGens.tasks.MinionTask;
import com.hadesdc.hadesGens.tasks.MobMergeTask;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.WorldType;
import org.bukkit.block.BlockState;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.util.logging.Logger;

public final class HadesGens extends JavaPlugin {

    private static Economy econ = null;

    private FileConfiguration generalSettings;
    private File generalSettingsFile;

    private GenManager genManager;
    private PlayerData playerData;
    private ScoreboardManager scoreboardManager;
    private SpawnerManager spawnerManager;
    private MobcoinManager mobcoinManager;
    private MinionManager minionManager;
    private IslandManager islandManager;
    private IslandLevelManager islandLevelManager;
    private MobcoinShopManager mobcoinShopManager;
    private CustomItemManager customItemManager;
    private PlayerShopManager playerShopManager;
    private IslandUpgradeManager islandUpgradeManager;
    private IslandInvitationManager islandInvitationManager;
    private GenGUI genGUI;
    private MobcoinShopGUI mobcoinShopGUI;
    private MobcoinEnchantGUI mobcoinEnchantGUI;
    private MobcoinUpgradeGUI mobcoinUpgradeGUI;
    private IslandGUI islandGUI;
    private PlayerShopCommand playerShopCommand;
    private PlayerShopGUI playerShopGUI;
    private GenConfig genConfig;
    private boolean debugMode;

    @Override
    public void onEnable() {
        createGeneralSettings();
        createSkyblockWorld();
        if (!setupEconomy()) {
            getLogger().severe(String.format("[%s] - Disabled due to no Vault dependency found!", getDescription().getName()));
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        this.debugMode = getGeneralSettings().getBoolean("settings.debug-mode", false);

        genManager = new GenManager();
        mobcoinManager = new MobcoinManager(this);
        spawnerManager = new SpawnerManager(this);
        minionManager = new MinionManager(this);
        islandManager = new IslandManager(this);
        islandLevelManager = new IslandLevelManager(this);
        mobcoinShopManager = new MobcoinShopManager(this);
        customItemManager = new CustomItemManager(this);
        playerShopManager = new PlayerShopManager(this);
        islandUpgradeManager = new IslandUpgradeManager(this);
        islandInvitationManager = new IslandInvitationManager(this);
        playerData = new PlayerData(this);
        scoreboardManager = new ScoreboardManager(this);
        genConfig = new GenConfig(this);

        genManager.loadGens(genConfig.loadGens());

        genGUI = new GenGUI(this);
        mobcoinShopGUI = new MobcoinShopGUI(this);
        mobcoinEnchantGUI = new MobcoinEnchantGUI(this);
        mobcoinUpgradeGUI = new MobcoinUpgradeGUI(this);
        islandGUI = new IslandGUI(this);
        playerShopCommand = new PlayerShopCommand(this);
        playerShopGUI = new PlayerShopGUI(this);

        registerListeners();
        registerCommands();

        new GenerationTask(this).runTaskTimer(this, 0L, 20L);
        new MinionTask(this).runTaskTimer(this, 0L, 100L);
        new MobMergeTask(this).runTaskTimer(this, 0L, 20L);
        new IslandLevelUpdateTask(this).runTaskTimer(this, 0L, 20 * 60 * 5);

        for (Player player : Bukkit.getOnlinePlayers()) {
            playerData.loadPlayerData(player);
            scoreboardManager.setScoreboard(player);
        }

        for (World world : Bukkit.getWorlds()) {
            for (org.bukkit.Chunk chunk : world.getLoadedChunks()) {
                for (BlockState blockState : chunk.getTileEntities()) {
                    if (blockState instanceof CreatureSpawner) {
                        CreatureSpawner spawner = (CreatureSpawner) blockState;
                        if (spawner.getPersistentDataContainer().has(spawnerManager.getSpawnerStackKey(), PersistentDataType.INTEGER)) {
                            spawnerManager.spawnStackDisplayArmorStand(spawner);
                        }
                    }
                }
            }
        }

        getLogger().info("HadesGens has been enabled!");
    }

    @Override
    public void onDisable() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (playerData != null) playerData.savePlayerData(player);
        }
        if (playerShopManager != null) playerShopManager.saveShops();
        if (minionManager != null) minionManager.saveMinions();
        if (islandManager != null) islandManager.saveIslands();
        if (islandUpgradeManager != null) islandUpgradeManager.saveUpgrades();

        for (World world : Bukkit.getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (spawnerManager != null && entity.getType() == EntityType.ARMOR_STAND && entity.getPersistentDataContainer().has(spawnerManager.getSpawnerDisplayTag(), PersistentDataType.STRING)) {
                    entity.remove();
                }
            }
        }
        getLogger().info(String.format("[%s] Disabled Version %s", getDescription().getName(), getDescription().getVersion()));
    }

    public FileConfiguration getGeneralSettings() {
        if (generalSettings == null) {
            reloadGeneralSettings();
        }
        return generalSettings;
    }

    public void reloadGeneralSettings() {
        if (generalSettingsFile == null) {
            generalSettingsFile = new File(getDataFolder(), "general_settings.yml");
        }
        generalSettings = YamlConfiguration.loadConfiguration(generalSettingsFile);
    }

    public void createGeneralSettings() {
        generalSettingsFile = new File(getDataFolder(), "general_settings.yml");
        if (!generalSettingsFile.exists()) {
            generalSettingsFile.getParentFile().mkdirs();
            saveResource("general_settings.yml", false);
        }

        generalSettings = new YamlConfiguration();
        try {
            generalSettings.load(generalSettingsFile);
        } catch (IOException | org.bukkit.configuration.InvalidConfigurationException e) {
            e.printStackTrace();
        }
    }

    private void registerListeners() {
        PlayerShopGUIListener playerShopGUIListener = new PlayerShopGUIListener(this);
        getServer().getPluginManager().registerEvents(new GenListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        getServer().getPluginManager().registerEvents(new MobListener(this), this);
        getServer().getPluginManager().registerEvents(new SpawnerListener(this), this);
        getServer().getPluginManager().registerEvents(new SpawnerInventoryListener(this), this);
        getServer().getPluginManager().registerEvents(new SpawnerShopListener(this), this);
        getServer().getPluginManager().registerEvents(new MinionListener(this), this);
        getServer().getPluginManager().registerEvents(new MinionInventoryListener(this), this);
        getServer().getPluginManager().registerEvents(new IslandProtectionListener(this), this);
        getServer().getPluginManager().registerEvents(new IslandUpgradeListener(this), this);
        getServer().getPluginManager().registerEvents(new MobcoinShopListener(this), this);
        getServer().getPluginManager().registerEvents(new MobcoinEnchantListener(this), this);
        getServer().getPluginManager().registerEvents(new MobcoinUpgradeListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerShopListener(this, playerShopGUIListener), this);
        getServer().getPluginManager().registerEvents(new IslandGUIListener(this), this);
        getServer().getPluginManager().registerEvents(playerShopGUIListener, this);
        getServer().getPluginManager().registerEvents(new SpawnerUpgradeListener(this), this);
        getServer().getPluginManager().registerEvents(new IslandMembersGUIListener(this), this);
        getServer().getPluginManager().registerEvents(new IslandSettingsGUIListener(this), this);
        getServer().getPluginManager().registerEvents(new OreGeneratorListener(this), this);
    }

    private void registerCommands() {
        getCommand("gens").setExecutor(new GenCommand(this));
        getCommand("minion").setExecutor(new MinionCommand(this));
        getCommand("island").setExecutor(new IslandCommand(this));
        getCommand("mobshop").setExecutor(new MobcoinShopCommand(this));
        getCommand("mobcoin").setExecutor(new MobcoinCommand(this));
        getCommand("upgradeitem").setExecutor(new UpgradeItemCommand(this));
        getCommand("givetiereditem").setExecutor(new GiveTieredItemCommand(this));
        getCommand("giveislandupgrade").setExecutor(new GiveIslandUpgradeCommand(this));
        getCommand("miniondebug").setExecutor(new MinionDebugCommand(this));
        getCommand("hadespawner").setExecutor(new HadesSpawnerCommand(this));
        getCommand("killcustommobs").setExecutor(new KillCustomMobsCommand(this));
        getCommand("playershop").setExecutor(playerShopCommand);
        getCommand("spawnershop").setExecutor(new SpawnerShopCommand(this));
    }

    private void createSkyblockWorld() {
        String worldName = getGeneralSettings().getString("island-settings.island-world-name", "skyblock_islands");
        if (Bukkit.getWorld(worldName) == null) {
            getLogger().info("Creating skyblock world: " + worldName);
            WorldCreator wc = new WorldCreator(worldName);
            wc.environment(World.Environment.NORMAL);
            wc.type(WorldType.FLAT);
            wc.generatorSettings("{\"structures\": {\"structures\": {}}, \"layers\": [], \"biome\":\"minecraft:the_void\"}");
            wc.createWorld();
        }
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) return false;
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) return false;
        econ = rsp.getProvider();
        return econ != null;
    }

    public GenManager getGenManager() { return genManager; }
    public PlayerData getPlayerData() { return playerData; }
    public ScoreboardManager getScoreboardManager() { return scoreboardManager; }
    public SpawnerManager getSpawnerManager() { return spawnerManager; }
    public MobcoinManager getMobcoinManager() { return mobcoinManager; }
    public MinionManager getMinionManager() { return minionManager; }
    public IslandManager getIslandManager() { return islandManager; }
    public IslandLevelManager getIslandLevelManager() { return islandLevelManager; }
    public MobcoinShopManager getMobcoinShopManager() { return mobcoinShopManager; }
    public CustomItemManager getCustomItemManager() { return customItemManager; }
    public PlayerShopManager getPlayerShopManager() { return playerShopManager; }
    public IslandUpgradeManager getIslandUpgradeManager() { return islandUpgradeManager; }
    public IslandInvitationManager getIslandInvitationManager() { return islandInvitationManager; }
    public GenGUI getGenGUI() { return genGUI; }
    public MobcoinShopGUI getMobcoinShopGUI() { return mobcoinShopGUI; }
    public MobcoinEnchantGUI getMobcoinEnchantGUI() { return mobcoinEnchantGUI; }
    public MobcoinUpgradeGUI getMobcoinUpgradeGUI() { return mobcoinUpgradeGUI; }
    public IslandGUI getIslandGUI() { return islandGUI; }
    public PlayerShopCommand getPlayerShopCommand() { return playerShopCommand; }
    public PlayerShopGUI getPlayerShopGUI() { return playerShopGUI; }
    public boolean isDebugMode() { return debugMode; }
    public static Economy getEconomy() { return econ; }
}
