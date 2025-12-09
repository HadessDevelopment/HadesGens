package com.hadesdc.hadesGens.skyblock;

import org.bukkit.Location;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class Island {

    private final UUID owner;
    private final List<UUID> members = new ArrayList<>();
    private final Map<IslandPermission, Boolean> memberPermissions = new HashMap<>();
    private Location home;
    private int level;

    public Island(UUID owner, Location home) {
        this.owner = owner;
        this.home = home;
        this.level = 0;
        // Default permissions for members
        memberPermissions.put(IslandPermission.BUILD, false);
        memberPermissions.put(IslandPermission.BREAK, false);
        memberPermissions.put(IslandPermission.INTERACT, true);
    }

    public UUID getOwner() {
        return owner;
    }

    public List<UUID> getMembers() {
        return Collections.unmodifiableList(members); // Return unmodifiable list
    }

    public void addMember(UUID member) {
        if (!members.contains(member)) {
            members.add(member);
        }
    }

    public void removeMember(UUID member) {
        members.remove(member);
    }

    public boolean isMember(UUID uuid) {
        return members.contains(uuid) || owner.equals(uuid);
    }

    public Location getHome() {
        return home;
    }

    public void setHome(Location home) {
        this.home = home;
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public boolean hasPermission(UUID member, IslandPermission permission) {
        if (owner.equals(member)) {
            return true; // Owner has all permissions
        }
        if (members.contains(member)) {
            return memberPermissions.getOrDefault(permission, false);
        }
        return false;
    }

    public void setPermission(IslandPermission permission, boolean value) {
        memberPermissions.put(permission, value);
    }

    public Map<IslandPermission, Boolean> getMemberPermissions() {
        return Collections.unmodifiableMap(memberPermissions); // Return unmodifiable map
    }
}
