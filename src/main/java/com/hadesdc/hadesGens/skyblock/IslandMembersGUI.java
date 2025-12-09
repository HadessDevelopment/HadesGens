package com.hadesdc.hadesGens.skyblock;

import com.hadesdc.hadesGens.HadesGens;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class IslandMembersGUI {

    private final HadesGens plugin;

    public IslandMembersGUI(HadesGens plugin) {
        this.plugin = plugin;
    }

    public void openMembersGUI(Player player, Island island) {
        String guiTitle = ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("gui-titles.island-members-gui", "&8Island Members"));
        Inventory gui = Bukkit.createInventory(null, 27, guiTitle);

        // Owner display
        OfflinePlayer ownerOfflinePlayer = Bukkit.getOfflinePlayer(island.getOwner());
        ItemStack ownerHead = getPlayerHead(island.getOwner());
        ItemMeta ownerMeta = ownerHead.getItemMeta();
        String ownerDisplayName = ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("island-members-gui-items.owner-display.display-name", "&6Island Owner: %player_name%"));
        ownerMeta.setDisplayName(ownerDisplayName.replace("%player_name%", ownerOfflinePlayer.getName() != null ? ownerOfflinePlayer.getName() : "Unknown"));
        ownerHead.setItemMeta(ownerMeta);
        gui.setItem(4, ownerHead); // Top center

        // Members list
        int slot = 10; // Start from second row, first slot
        for (UUID memberUUID : island.getMembers()) {
            OfflinePlayer memberOfflinePlayer = Bukkit.getOfflinePlayer(memberUUID);
            ItemStack memberHead = getPlayerHead(memberUUID);
            ItemMeta memberMeta = memberHead.getItemMeta();
            String memberDisplayName = ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("island-members-gui-items.member-display.display-name", "&bMember: %player_name%"));
            memberMeta.setDisplayName(memberDisplayName.replace("%player_name%", memberOfflinePlayer.getName() != null ? memberOfflinePlayer.getName() : "Unknown"));
            
            List<String> memberLore = plugin.getGeneralSettings().getStringList("island-members-gui-items.member-display.lore").stream()
                    .map(line -> ChatColor.translateAlternateColorCodes('&', line))
                    .collect(Collectors.toList());
            memberMeta.setLore(memberLore);
            memberHead.setItemMeta(memberMeta);
            gui.setItem(slot++, memberHead);
            if (slot == 17) slot = 19; // Skip middle row, go to next
        }

        // Invite button
        gui.setItem(22, createGuiItem("island-members-gui-items.invite-button")); // Bottom center

        // Back button
        gui.setItem(18, createGuiItem("island-members-gui-items.back-button")); // Bottom left

        player.openInventory(gui);
    }

    private ItemStack getPlayerHead(UUID uuid) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) head.getItemMeta();
        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(uuid);
        meta.setOwningPlayer(offlinePlayer);
        head.setItemMeta(meta);
        return head;
    }

    private ItemStack createGuiItem(String path) {
        ConfigurationSection section = plugin.getGeneralSettings().getConfigurationSection(path);
        if (section == null) {
            plugin.getLogger().warning("Missing configuration section for IslandMembersGUI item: " + path);
            return new ItemStack(Material.BARRIER); // Return a barrier as a fallback
        }

        Material material = Material.matchMaterial(section.getString("material", "STONE"));
        if (material == null) {
            plugin.getLogger().warning("Invalid material for IslandMembersGUI item at " + path + ". Using STONE.");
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
}
