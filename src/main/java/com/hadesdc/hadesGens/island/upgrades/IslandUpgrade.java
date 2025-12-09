package com.hadesdc.hadesGens.island.upgrades;

import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;

import java.util.UUID;

public class IslandUpgrade {

    private final IslandUpgradeType type;
    private final Location location;
    private int level;
    private UUID nametagUUID; // Store UUID for persistence
    private transient ArmorStand nametag; // Transient so it's not saved directly, re-linked on load

    public IslandUpgrade(IslandUpgradeType type, Location location, int level) {
        this.type = type;
        this.location = location;
        this.level = level;
    }

    public IslandUpgrade(IslandUpgradeType type, Location location, int level, UUID nametagUUID) {
        this.type = type;
        this.location = location;
        this.level = level;
        this.nametagUUID = nametagUUID;
    }

    public IslandUpgradeType getType() {
        return type;
    }

    public Location getLocation() {
        return location;
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public UUID getNametagUUID() {
        return nametagUUID;
    }

    public void setNametagUUID(UUID nametagUUID) {
        this.nametagUUID = nametagUUID;
    }

    public ArmorStand getNametag() {
        return nametag;
    }

    public void setNametag(ArmorStand nametag) {
        this.nametag = nametag;
    }
}
