package com.hadesdc.hadesGens.mobcoins.shop;

import com.hadesdc.hadesGens.HadesGens;
import com.hadesdc.hadesGens.items.CustomItemManager;
import com.hadesdc.hadesGens.mobcoins.MobcoinManager;
import org.bukkit.ChatColor;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public class MobcoinEnchantListener implements Listener {

    private final HadesGens plugin;
    private final MobcoinManager mobcoinManager;
    private final CustomItemManager customItemManager;

    public MobcoinEnchantListener(HadesGens plugin) {
        this.plugin = plugin;
        this.mobcoinManager = plugin.getMobcoinManager();
        this.customItemManager = plugin.getCustomItemManager();
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        String guiTitle = ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("gui-titles.mobcoin-enchant-gui", "&8Enchantment Shop"));

        if (!event.getView().getTitle().equals(guiTitle)) {
            return;
        }

        event.setCancelled(true);

        ItemStack clickedItem = event.getCurrentItem();
        if (clickedItem == null || !clickedItem.hasItemMeta()) {
            return;
        }

        Player player = (Player) event.getWhoClicked();
        ItemStack sword = player.getInventory().getItemInMainHand();

        // Check if player is holding a Coin Hunter Sword
        if (sword == null || !sword.hasItemMeta() || !sword.getItemMeta().getPersistentDataContainer().has(customItemManager.customItemIdKey, PersistentDataType.STRING) || !sword.getItemMeta().getPersistentDataContainer().get(customItemManager.customItemIdKey, PersistentDataType.STRING).equals("coinhunter_sword")) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-enchant-listener-messages.not-holding-sword", "&cYou must be holding a Coin Hunter Sword to enchant it!")));
            return;
        }

        ItemMeta clickedMeta = clickedItem.getItemMeta();
        String enchantId = clickedMeta.getPersistentDataContainer().get(new NamespacedKey(plugin, "enchant_id"), PersistentDataType.STRING);
        Integer enchantLevel = clickedMeta.getPersistentDataContainer().get(new NamespacedKey(plugin, "enchant_level"), PersistentDataType.INTEGER);
        Double cost = clickedMeta.getPersistentDataContainer().get(new NamespacedKey(plugin, "enchant_cost"), PersistentDataType.DOUBLE);

        if (enchantId != null && enchantLevel != null && cost != null) {
            Enchantment enchant = Enchantment.getByKey(NamespacedKey.minecraft(enchantId.split(":")[1]));
            if (enchant == null) {
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-enchant-listener-messages.invalid-enchantment", "&cInvalid enchantment.")));
                return;
            }

            if (mobcoinManager.takeMobcoins(player.getUniqueId(), cost)) {
                ItemMeta swordMeta = sword.getItemMeta();
                swordMeta.addEnchant(enchant, enchantLevel, true);
                sword.setItemMeta(swordMeta);
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-enchant-listener-messages.purchase-success", "&aYour Coin Hunter Sword has been enchanted with %enchant_name% %enchant_level%!"))
                        .replace("%enchant_name%", enchant.getKey().getKey())
                        .replace("%enchant_level%", String.valueOf(enchantLevel)));
                player.closeInventory();
            } else {
                player.sendMessage(ChatColor.translateAlternateColorCodes('&', plugin.getGeneralSettings().getString("mobcoin-enchant-listener-messages.not-enough-mobcoins", "&cYou don't have enough mobcoins for that!")));
            }
        }
    }
}
