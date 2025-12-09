package com.hadesdc.hadesGens.listeners;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.commands.PlayerShopCommand;
import com.hadesdc.hadesGens.playershops.PlayerShop;
import com.hadesdc.hadesGens.playershops.PlayerShopManager;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class PlayerShopListener implements Listener {

    private final HadesGens plugin;
    private final PlayerShopManager shopManager;
    private final Economy economy;
    private final PlayerShopGUIListener playerShopGUIListener;

    public PlayerShopListener(HadesGens plugin, PlayerShopGUIListener playerShopGUIListener) {
        this.plugin = plugin;
        this.shopManager = plugin.getPlayerShopManager();
        this.economy = HadesGens.getEconomy();
        this.playerShopGUIListener = playerShopGUIListener;
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        PlayerShopCommand.ShopCreationState state = plugin.getPlayerShopCommand().getCreationStates().get(player.getUniqueId());

        if (state != null) {
            event.setCancelled(true); // Cancel all interactions during shop creation

            if (state.currentAction == PlayerShopCommand.ShopCreationState.Action.CREATE_SHOP) {
                if (event.getAction() == Action.RIGHT_CLICK_BLOCK && event.getClickedBlock() != null && event.getClickedBlock().getType() == Material.CHEST) {
                    state.chestLocation = event.getClickedBlock().getLocation();
                    player.sendMessage(ChatColor.GREEN + "Chest selected. Now hold the item you want to sell in your main hand and type 'next'.");
                    state.step = 1;
                } else {
                    player.sendMessage(ChatColor.RED + "Please right-click a chest.");
                }
            } else if (state.currentAction == PlayerShopCommand.ShopCreationState.Action.REMOVE_SHOP) {
                if (event.getAction() == Action.RIGHT_CLICK_BLOCK && event.getClickedBlock() != null && event.getClickedBlock().getType() == Material.CHEST) {
                    PlayerShop shopToRemove = shopManager.getShop(event.getClickedBlock().getLocation());
                    if (shopToRemove != null && shopToRemove.getOwner().equals(player.getUniqueId())) {
                        shopManager.removeShop(event.getClickedBlock().getLocation());
                        player.sendMessage(ChatColor.GREEN + "Shop removed successfully!");
                    } else {
                        player.sendMessage(ChatColor.RED + "This is not your shop, or no shop exists here.");
                    }
                    plugin.getPlayerShopCommand().getCreationStates().remove(player.getUniqueId());
                } else {
                    player.sendMessage(ChatColor.RED + "Please right-click the chest of the shop you want to remove.");
                }
            }
            return;
        }

        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Block clickedBlock = event.getClickedBlock();
        if (clickedBlock == null || clickedBlock.getType() != Material.CHEST) return;

        PlayerShop shop = shopManager.getShop(clickedBlock.getLocation());

        if (shop != null) {
            // If the player is the owner and is NOT sneaking, let them open the chest normally to manage stock.
            if (shop.getOwner().equals(player.getUniqueId()) && !player.isSneaking()) {
                return; // Do not cancel the event, allow normal chest interaction.
            }
            
            // If the player is the owner and IS sneaking, open the management GUI.
            if (shop.getOwner().equals(player.getUniqueId()) && player.isSneaking()) {
                event.setCancelled(true);
                plugin.getPlayerShopGUI().openShopManagementGUI(player, shop);
                return;
            }

            // If the player is not the owner, proceed with buy logic.
            event.setCancelled(true);
            if (shop.getOwner().equals(player.getUniqueId())) {
                player.sendMessage(ChatColor.YELLOW + "This is your shop. You cannot buy from yourself.");
                return;
            }

            Chest chest = (Chest) shop.getChestLocation().getBlock().getState();
            Inventory chestInventory = chest.getInventory();

            ItemStack itemForSale = shop.getItemForSale().clone();
            itemForSale.setAmount(shop.getQuantity());

            if (!chestInventory.containsAtLeast(itemForSale, shop.getQuantity())) {
                player.sendMessage(ChatColor.RED + "This shop is out of stock.");
                return;
            }

            if (economy.getBalance(player) >= shop.getPrice()) {
                economy.withdrawPlayer(player, shop.getPrice());
                shop.addEarnings(shop.getPrice());

                chestInventory.removeItem(itemForSale);
                player.getInventory().addItem(itemForSale);

                player.sendMessage(ChatColor.GREEN + "You purchased " + shop.getQuantity() + "x " + shop.getItemDisplayName() + " for $" + shop.getPrice());
            } else {
                player.sendMessage(ChatColor.RED + "You cannot afford this item.");
            }
        }
    }

    @EventHandler
    public void onAsyncPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        PlayerShopCommand.ShopCreationState creationState = plugin.getPlayerShopCommand().getCreationStates().get(player.getUniqueId());
        PlayerShopGUIListener.ShopUpdateState updateState = playerShopGUIListener.getUpdateStates().get(player.getUniqueId());

        if (creationState != null) {
            handleShopCreation(event, player, creationState);
        } else if (updateState != null) {
            handleShopUpdate(event, player, updateState);
        }
    }

    private void handleShopCreation(AsyncPlayerChatEvent event, Player player, PlayerShopCommand.ShopCreationState state) {
        event.setCancelled(true);
        String message = event.getMessage();

        Bukkit.getScheduler().runTask(plugin, () -> {
            if (message.equalsIgnoreCase("cancel")) {
                plugin.getPlayerShopCommand().getCreationStates().remove(player.getUniqueId());
                player.sendMessage(ChatColor.RED + "Shop creation cancelled.");
                return;
            }

            switch (state.step) {
                case 1:
                    ItemStack itemInHand = player.getInventory().getItemInMainHand();
                    if (itemInHand == null || itemInHand.getType() == Material.AIR) {
                        player.sendMessage(ChatColor.RED + "You must be holding the item you want to sell. Type 'next' when ready.");
                        return;
                    }
                    state.itemForSale = itemInHand.clone();
                    player.sendMessage(ChatColor.GREEN + "Item selected. Now type the price per item.");
                    state.step = 2;
                    break;
                case 2:
                    try {
                        state.price = Double.parseDouble(message);
                        if (state.price <= 0) {
                            player.sendMessage(ChatColor.RED + "Price must be a positive number.");
                            return;
                        }
                        player.sendMessage(ChatColor.GREEN + "Price set. Now type the quantity per transaction.");
                        state.step = 3;
                    } catch (NumberFormatException e) {
                        player.sendMessage(ChatColor.RED + "Invalid price. Please enter a number.");
                    }
                    break;
                case 3:
                    try {
                        state.quantity = Integer.parseInt(message);
                        if (state.quantity <= 0) {
                            player.sendMessage(ChatColor.RED + "Quantity must be a positive number.");
                            return;
                        }
                        String itemDisplayName = state.itemForSale.hasItemMeta() && state.itemForSale.getItemMeta().hasDisplayName()
                                ? state.itemForSale.getItemMeta().getDisplayName()
                                : state.itemForSale.getType().name().replace("_", " ");
                        PlayerShop shop = new PlayerShop(player.getUniqueId(), state.chestLocation, state.itemForSale, state.price, state.quantity, itemDisplayName);
                        shopManager.addShop(shop);
                        player.sendMessage(ChatColor.GREEN + "Shop created successfully!");
                        plugin.getPlayerShopCommand().getCreationStates().remove(player.getUniqueId());
                    } catch (NumberFormatException e) {
                        player.sendMessage(ChatColor.RED + "Invalid quantity. Please enter a number.");
                    }
                    break;
            }
        });
    }

    private void handleShopUpdate(AsyncPlayerChatEvent event, Player player, PlayerShopGUIListener.ShopUpdateState state) {
        event.setCancelled(true);
        String message = event.getMessage();

        Bukkit.getScheduler().runTask(plugin, () -> {
            if (message.equalsIgnoreCase("cancel")) {
                playerShopGUIListener.getUpdateStates().remove(player.getUniqueId());
                player.sendMessage(ChatColor.RED + "Shop update cancelled.");
                return;
            }

            PlayerShop shop = state.shop;
            switch (state.action) {
                case SET_ITEM:
                    ItemStack itemInHand = player.getInventory().getItemInMainHand();
                    if (itemInHand == null || itemInHand.getType() == Material.AIR) {
                        player.sendMessage(ChatColor.RED + "You must be holding an item to set it.");
                        return;
                    }
                    shop.setItemForSale(itemInHand);
                    shop.setItemDisplayName(itemInHand.hasItemMeta() && itemInHand.getItemMeta().hasDisplayName()
                            ? itemInHand.getItemMeta().getDisplayName()
                            : itemInHand.getType().name().replace("_", " "));
                    shopManager.updateShopDisplay(shop);
                    player.sendMessage(ChatColor.GREEN + "Shop item updated successfully!");
                    break;
                case SET_PRICE:
                    try {
                        double price = Double.parseDouble(message);
                        if (price <= 0) {
                            player.sendMessage(ChatColor.RED + "Price must be a positive number.");
                            return;
                        }
                        shop.setPrice(price);
                        shopManager.updateShopDisplay(shop);
                        player.sendMessage(ChatColor.GREEN + "Shop price updated successfully!");
                    } catch (NumberFormatException e) {
                        player.sendMessage(ChatColor.RED + "Invalid price. Please enter a number.");
                    }
                    break;
                case SET_QUANTITY:
                    try {
                        int quantity = Integer.parseInt(message);
                        if (quantity <= 0) {
                            player.sendMessage(ChatColor.RED + "Quantity must be a positive number.");
                            return;
                        }
                        shop.setQuantity(quantity);
                        shopManager.updateShopDisplay(shop);
                        player.sendMessage(ChatColor.GREEN + "Shop quantity updated successfully!");
                    } catch (NumberFormatException e) {
                        player.sendMessage(ChatColor.RED + "Invalid quantity. Please enter a number.");
                    }
                    break;
            }
            playerShopGUIListener.getUpdateStates().remove(player.getUniqueId());
        });
    }
}
