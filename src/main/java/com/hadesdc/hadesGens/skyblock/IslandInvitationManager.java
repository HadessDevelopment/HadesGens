package com.hadesdc.hadesGens.skyblock;

import com.hadesdc.hadesGens.HadesGens;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class IslandInvitationManager {

    private final HadesGens plugin;
    private final Map<UUID, Island> pendingInvites = new HashMap<>(); // Player UUID -> Island they are invited to

    public IslandInvitationManager(HadesGens plugin) {
        this.plugin = plugin;
    }

    public void addInvitation(Player invitedPlayer, Island island) {
        pendingInvites.put(invitedPlayer.getUniqueId(), island);
    }

    public Island getInvitation(Player player) {
        return pendingInvites.get(player.getUniqueId());
    }

    public void removeInvitation(Player player) {
        pendingInvites.remove(player.getUniqueId());
    }
}
