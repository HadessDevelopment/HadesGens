package com.hadesdc.hadesGens.mobcoins.shop;

import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.Collections;
import java.util.Map;

public class ShopGUI {

    private final String id;
    private final String title;
    private final int size;
    private final ItemStack fillerItem;
    private final Map<Integer, ShopItem> items;

    public ShopGUI(String id, String title, int size, ItemStack fillerItem, Map<Integer, ShopItem> items) {
        this.id = id;
        this.title = title;
        this.size = size;
        this.fillerItem = fillerItem;
        this.items = items;
    }

    public Inventory build() {
        Inventory gui = Bukkit.createInventory(null, size, title);
        if (fillerItem != null) {
            for (int i = 0; i < size; i++) {
                gui.setItem(i, fillerItem);
            }
        }
        for (Map.Entry<Integer, ShopItem> entry : items.entrySet()) {
            gui.setItem(entry.getKey(), entry.getValue().getDisplayItem());
        }
        return gui;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public int getSize() {
        return size;
    }

    public ItemStack getFillerItem() {
        return fillerItem;
    }

    public Map<Integer, ShopItem> getItems() {
        return Collections.unmodifiableMap(items); // Return unmodifiable map
    }
}
