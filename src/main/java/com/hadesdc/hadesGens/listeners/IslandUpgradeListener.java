package com.hadesdc.hadesGens.listeners;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.island.upgrades.IslandUpgrade;
import com.hadesdc.hadesGens.island.upgrades.IslandUpgradeManager;
import com.hadesdc.hadesGens.island.upgrades.IslandUpgradeType;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;

public class IslandUpgradeListener implements Listener {

    private final HadesGens plugin;
    private final IslandUpgradeManager upgradeManager;

    public IslandUpgradeListener(HadesGens plugin) {
        this.plugin = plugin;
        this.upgradeManager = plugin.getIslandUpgradeManager();
    }

    @EventHandler
    public void onUpgradePlace(BlockPlaceEvent event) {
        ItemStack item = event.getItemInHand();
        IslandUpgradeType type = upgradeManager.getUpgradeTypeFromItem(item);
        if (type == null) return;

        int level = upgradeManager.getUpgradeLevelFromItem(item);
        IslandUpgrade upgrade = new IslandUpgrade(type, event.getBlock().getLocation(), level);
        upgradeManager.addUpgrade(upgrade);
        event.getPlayer().sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("island-upgrade-listener-messages.place-success", "&aYou have placed an %type% (Level %level%)."))
                .replace("%type%", type.getDisplayName())
                .replace("%level%", String.valueOf(level)));
    }

    @EventHandler
    public void onUpgradeBreak(BlockBreakEvent event) {
        IslandUpgrade upgrade = upgradeManager.getUpgrade(event.getBlock().getLocation());
        if (upgrade == null) return;

        if (event.getPlayer().getGameMode() != GameMode.CREATIVE) {
            event.getBlock().getWorld().dropItemNaturally(event.getBlock().getLocation(), upgradeManager.createUpgradeItem(upgrade.getType(), upgrade.getLevel()));
        }
        upgradeManager.removeUpgrade(event.getBlock().getLocation());
        event.getPlayer().sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("island-upgrade-listener-messages.break-success", "&eYou have picked up an %type%."))
                .replace("%type%", upgrade.getType().getDisplayName()));
    }
}
