package com.hadesdc.hadesGens.commands;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.minions.MinionManager;
import com.hadesdc.hadesGens.minions.MinionType;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class MinionCommand implements CommandExecutor {

    private final HadesGens plugin;
    private final MinionManager minionManager;
    private final NamespacedKey minionTypeIdKey;

    public MinionCommand(HadesGens plugin) {
        this.plugin = plugin;
        this.minionManager = plugin.getMinionManager();
        this.minionTypeIdKey = new NamespacedKey(plugin, "minion_type_id");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-command-messages.player-only", "&cThis command can only be run by a player.")));
            return true;
        }

        Player player = (Player) sender;

        if (!minionManager.isMinionsEnabled()) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-command-messages.minion-system-disabled", "&cThe minion system is currently disabled.")));
            return true;
        }

        if (args.length != 1) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-command-messages.usage", "&cUsage: /minion <type>")));
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-command-messages.available-types-header", "&e--- Available Minion Types ---")));

            Map<String, List<MinionType>> minionsByCategory = minionManager.getAllMinionTypes().stream()
                    .collect(Collectors.groupingBy(
                            type -> type.getId().split("_")[0], // Extract category (e.g., "miner", "farmer")
                            Collectors.toList()
                    ));

            minionsByCategory.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey()) // Sort categories alphabetically
                    .forEach(entry -> {
                        String category = entry.getKey();
                        String types = entry.getValue().stream()
                                .sorted(Comparator.comparing(MinionType::getId)) // Sort types within category
                                .map(MinionType::getId)
                                .collect(Collectors.joining(", "));
                        player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-command-messages.type-list-format", "&b%category%: &f%types%"))
                                .replace("%category%", capitalize(category))
                                .replace("%types%", types));
                    });
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-command-messages.available-types-footer", "&e------------------------------")));
            return true;
        }

        MinionType type = minionManager.getMinionType(args[0].toLowerCase());

        if (type != null) {
            ItemStack minionItem = createMinionItem(type);
            player.getInventory().addItem(minionItem);
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-command-messages.received-minion", "&aYou have received a %minion_display_name% Minion!"))
                    .replace("%minion_display_name%", type.getDisplayName()));
        } else {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("minion-command-messages.invalid-type", "&cInvalid minion type. Use /minion to see available types.")));
        }

        return true;
    }

    private ItemStack createMinionItem(MinionType type) {
        ItemStack item = new ItemStack(Material.ARMOR_STAND);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) { // Null check for ItemMeta
            meta.setDisplayName(ChatColor.YELLOW + type.getDisplayName() + " Minion");
            meta.setLore(Collections.singletonList(ChatColor.GRAY + "Place this to summon your minion!"));
            meta.getPersistentDataContainer().set(minionTypeIdKey, PersistentDataType.STRING, type.getId());
            item.setItemMeta(meta);
        }
        return item;
    }

    private String capitalize(String str) {
        if (str == null || str.isEmpty()) return str;
        return str.substring(0, 1).toUpperCase() + str.substring(1);
    }
}
