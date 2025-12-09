package com.hadesdc.hadesGens.commands;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.playershops.PlayerShop;
import com.hadesdc.hadesGens.playershops.PlayerShopManager;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PlayerShopCommand implements CommandExecutor {

    private final HadesGens plugin;
    private final PlayerShopManager shopManager;
    private final Map<UUID, ShopCreationState> creationStates = new HashMap<>();

    public PlayerShopCommand(HadesGens plugin) {
        this.plugin = plugin;
        this.shopManager = plugin.getPlayerShopManager();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("player-shop-command-messages.player-only", "This command can only be run by a player.")));
            return true;
        }

        Player player = (Player) sender;

        if (!player.hasPermission("hadesgens.command.playershop")) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("player-shop-command-messages.no-permission", "You do not have permission to use this command.")));
            return true;
        }

        if (args.length == 0) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("player-shop-command-messages.help-header", "--- Player Shop Help ---")));
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("player-shop-command-messages.help-create", "/playershop create - Start creating a new shop.")));
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("player-shop-command-messages.help-remove", "/playershop remove - Remove the shop you are looking at.")));
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("player-shop-command-messages.help-save", "/playershop save - Save all player shops (admin).")));
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "create":
                if (creationStates.containsKey(player.getUniqueId())) {
                    player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("player-shop-command-messages.already-in-creation", "You are already in shop creation mode. Type 'cancel' to exit.")));
                    return true;
                }
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("player-shop-command-messages.create-start", "Starting shop creation. Right-click the chest you want to use for your shop.")));
                creationStates.put(player.getUniqueId(), new ShopCreationState());
                return true;
            case "remove":
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("player-shop-command-messages.remove-start", "Right-click the shop's chest to remove it. Type 'cancel' to exit.")));
                creationStates.put(player.getUniqueId(), new ShopCreationState(ShopCreationState.Action.REMOVE_SHOP));
                return true;
            case "save":
                if (!player.hasPermission("hadesgens.admin.playershop")) {
                    player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("player-shop-command-messages.save-no-permission", "You do not have permission to save shops.")));
                    return true;
                }
                shopManager.saveShops();
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("player-shop-command-messages.shops-saved", "Player shops saved.")));
                return true;
            default:
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("player-shop-command-messages.unknown-subcommand", "Unknown subcommand. Use /playershop for help.")));
                return true;
        }
    }

    public static class ShopCreationState {
        public enum Action { CREATE_SHOP, REMOVE_SHOP }
        public Action currentAction = Action.CREATE_SHOP;
        public Location chestLocation;
        public ItemStack itemForSale;
        public double price;
        public int quantity;
        public int step = 0; // 0: select chest, 1: hold item, 2: enter price, 3: enter quantity

        public ShopCreationState() {} // Default constructor for CREATE_SHOP
        public ShopCreationState(Action action) { // Constructor for other actions
            this.currentAction = action;
        }
    }

    public Map<UUID, ShopCreationState> getCreationStates() {
        return creationStates;
    }
}
