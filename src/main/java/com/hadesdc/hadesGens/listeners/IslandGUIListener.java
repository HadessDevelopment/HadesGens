package com.hadesdc.hadesGens.listeners;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.skyblock.Island;
import com.hadesdc.hadesGens.skyblock.IslandManager;
import com.hadesdc.hadesGens.skyblock.IslandMembersGUI;
import com.hadesdc.hadesGens.skyblock.IslandSettingsGUI;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class IslandGUIListener implements Listener {

    private final HadesGens plugin;
    private final IslandManager islandManager;
    private final IslandMembersGUI membersGUI;
    private final IslandSettingsGUI settingsGUI;

    public IslandGUIListener(HadesGens plugin) {
        this.plugin = plugin;
        this.islandManager = plugin.getIslandManager();
        this.membersGUI = new IslandMembersGUI(plugin);
        this.settingsGUI = new IslandSettingsGUI(plugin);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        String guiTitle = ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("gui-titles.island-gui", "&8Your Island"));

        if (!event.getView().getTitle().equals(guiTitle)) {
            return;
        }

        event.setCancelled(true);

        Player player = (Player) event.getWhoClicked();
        ItemStack clickedItem = event.getCurrentItem();

        if (clickedItem == null || clickedItem.getType() == Material.AIR) {
            return;
        }

        Island island = islandManager.getIsland(player.getUniqueId());

        String createIslandMaterial = plugin.getGeneralSettings().getString("island-gui-items.create-island.material", "GRASS_BLOCK");
        String teleportHomeMaterial = plugin.getGeneralSettings().getString("island-gui-items.teleport-home.material", "ENDER_PEARL");
        String membersMaterial = plugin.getGeneralSettings().getString("island-gui-items.island-members.material", "PLAYER_HEAD");
        String settingsMaterial = plugin.getGeneralSettings().getString("island-gui-items.island-settings.material", "REDSTONE");

        if (island == null) {
            // Handle create island button click
            if (clickedItem.getType().name().equals(createIslandMaterial)) {
                Island newIsland = islandManager.createNewIsland(player.getUniqueId());
                if (newIsland != null) {
                    player.teleport(newIsland.getHome());
                    player.sendMessage(ChatColor.GREEN + "Your island has been created!");
                } else {
                    player.sendMessage(ChatColor.RED + "Could not create your island. Please contact an administrator.");
                }
                player.closeInventory();
            }
        } else {
            // Handle management button clicks
            if (clickedItem.getType().name().equals(teleportHomeMaterial)) {
                player.teleport(island.getHome());
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("island-gui-listener-messages.teleport-success", "&aTeleported to your island home.")));
                player.closeInventory();
            } else if (clickedItem.getType().name().equals(membersMaterial)) {
                membersGUI.openMembersGUI(player, island);
            } else if (clickedItem.getType().name().equals(settingsMaterial)) {
                settingsGUI.openSettingsGUI(player, island);
            }
        }
    }
}
