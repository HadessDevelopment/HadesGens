package com.hadesdc.hadesGens.listeners;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.skyblock.Island;
import com.hadesdc.hadesGens.skyblock.IslandManager;
import com.hadesdc.hadesGens.skyblock.IslandPermission;
import com.hadesdc.hadesGens.skyblock.IslandSettingsGUI;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class IslandSettingsGUIListener implements Listener {

    private final HadesGens plugin;
    private final IslandManager islandManager;
    private final IslandSettingsGUI settingsGUI;

    public IslandSettingsGUIListener(HadesGens plugin) {
        this.plugin = plugin;
        this.islandManager = plugin.getIslandManager();
        this.settingsGUI = new IslandSettingsGUI(plugin);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        String guiTitle = ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("gui-titles.island-settings-gui", "&8Island Settings"));
        if (!event.getView().getTitle().equals(guiTitle)) {
            return;
        }

        event.setCancelled(true);

        Player player = (Player) event.getWhoClicked();
        Island island = islandManager.getIsland(player.getUniqueId());

        if (island == null || !island.getOwner().equals(player.getUniqueId())) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("island-gui-listener-messages.not-owner", "&cYou are not the owner of this island.")));
            player.closeInventory();
            return;
        }

        ItemStack clickedItem = event.getCurrentItem();
        if (clickedItem == null || clickedItem.getType() == Material.AIR) {
            return;
        }

        if (clickedItem.getType() == Material.ARROW) { // Back button
            plugin.getIslandGUI().openIslandGUI(player);
            return;
        }

        // Find which permission was clicked based on the display name
        for (IslandPermission perm : IslandPermission.values()) {
            if (clickedItem.getItemMeta().getDisplayName().contains(perm.getDisplayName())) {
                // Get the current status, toggle it, and set it back
                boolean currentStatus = island.getMemberPermissions().getOrDefault(perm, false);
                island.setPermission(perm, !currentStatus);
                
                player.sendMessage(ChatColor.GREEN + "Permission " + perm.getDisplayName() + " toggled to " + (!currentStatus ? "enabled" : "disabled") + " for members.");
                
                // Refresh the GUI to show the change
                settingsGUI.openSettingsGUI(player, island);
                return;
            }
        }
    }
}
