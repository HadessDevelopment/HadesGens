package com.hadesdc.hadesGens.skyblock;

public enum IslandPermission {
    BUILD("Build", "Allows members to place blocks."),
    BREAK("Break", "Allows members to break blocks."),
    INTERACT("Interact", "Allows members to interact with blocks (chests, doors, etc.).");

    private final String displayName;
    private final String description;

    IslandPermission(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }
}
