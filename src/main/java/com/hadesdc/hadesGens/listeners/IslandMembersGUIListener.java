package com.hadesdc.hadesGens.listeners;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.skyblock.Island;
import com.hadesdc.hadesGens.skyblock.IslandInvitationManager;
import com.hadesdc.hadesGens.skyblock.IslandManager;
import com.hadesdc.hadesGens.skyblock.IslandMembersGUI;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class IslandMembersGUIListener implements Listener {

    private final HadesGens plugin;
    private final IslandManager islandManager;
    private final IslandMembersGUI membersGUI;

    // Map to track players in invite conversation
    private final Map<UUID, Island> invitingPlayers = new HashMap<>();

    public IslandMembersGUIListener(HadesGens plugin) {
        this.plugin = plugin;
        this.islandManager = plugin.getIslandManager();
        this.membersGUI = new IslandMembersGUI(plugin);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        String guiTitle = ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("gui-titles.island-members-gui", "&8Island Members"));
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

        if (clickedItem.getType() == Material.PLAYER_HEAD) {
            ItemMeta meta = clickedItem.getItemMeta();
            if (meta instanceof SkullMeta) {
                SkullMeta skullMeta = (SkullMeta) meta;
                if (skullMeta.hasOwner()) {
                    OfflinePlayer clickedMember = skullMeta.getOwningPlayer();
                    if (clickedMember != null && clickedMember.getUniqueId() != null) {
                        if (clickedMember.getUniqueId().equals(island.getOwner())) {
                            player.sendMessage(ChatColor.RED + "You cannot kick yourself (the owner).");
                            return;
                        }
                        // Kick member logic
                        islandManager.kickPlayer(player, clickedMember);
                        membersGUI.openMembersGUI(player, island); // Refresh GUI
                        return;
                    }
                }
            }
        }

        if (clickedItem.getType() == Material.PLAYER_HEAD && clickedItem.hasItemMeta() && clickedItem.getItemMeta().hasDisplayName() && clickedItem.getItemMeta().getDisplayName().equals(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("island-members-gui-items.invite-button.display-name", "&aInvite New Member")))) {
            player.closeInventory();
            player.sendMessage(ChatColor.GREEN + "Type the name of the player you want to invite to your island. Type 'cancel' to stop.");
            invitingPlayers.put(player.getUniqueId(), island);
        }
    }

    @EventHandler
    public void onAsyncPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        Island island = invitingPlayers.get(player.getUniqueId());

        if (island != null) {
            event.setCancelled(true);
            String message = event.getMessage();

            // All subsequent operations that interact with Bukkit API or modify plugin state
            // must be run on the main thread.
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (message.equalsIgnoreCase("cancel")) {
                    invitingPlayers.remove(player.getUniqueId());
                    player.sendMessage(ChatColor.RED + "Island invite cancelled.");
                    return;
                }

                Player invitedPlayer = Bukkit.getPlayer(message);
                if (invitedPlayer == null) {
                    player.sendMessage(ChatColor.RED + "Player '" + message + "' not found or is offline.");
                    return;
                }

                islandManager.invitePlayer(player, invitedPlayer);
                invitingPlayers.remove(player.getUniqueId());
                membersGUI.openMembersGUI(player, island); // Reopen GUI
            });
        }
    }
}
