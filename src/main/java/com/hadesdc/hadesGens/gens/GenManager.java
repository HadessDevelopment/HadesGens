package com.hadesdc.hadesGens.gens;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap; // Import for potential thread safety

public class GenManager {

    // All available generators loaded from config
    private final List<Gen> availableGens = new ArrayList<>();
    // Map of player UUIDs to the generators they own (Gen -> count)
    // Using ConcurrentHashMap for thread safety, as player data might be accessed/modified from different threads
    private final Map<UUID, Map<Gen, Integer>> playerGens = new ConcurrentHashMap<>();

    public void loadGens(List<Gen> gens) {
        availableGens.clear();
        availableGens.addAll(gens);
    }

    public List<Gen> getAvailableGens() {
        return Collections.unmodifiableList(availableGens); // Return unmodifiable list
    }

    public Gen getGenByName(String name) {
        // Using a stream for a more modern approach
        return availableGens.stream()
                .filter(gen -> gen.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElse(null);
    }

    public void addGen(UUID player, Gen gen, int amount) {
        playerGens.computeIfAbsent(player, k -> new ConcurrentHashMap<>()).merge(gen, amount, Integer::sum);
    }

    public Map<Gen, Integer> getPlayerGens(UUID player) {
        // Return an unmodifiable map to prevent external modification of the internal state
        return Collections.unmodifiableMap(playerGens.getOrDefault(player, Collections.emptyMap()));
    }

    public int getPlayerGenCount(UUID player, Gen gen) {
        return getPlayerGens(player).getOrDefault(gen, 0);
    }

    // Methods for data persistence
    public void setPlayerGens(UUID player, Map<Gen, Integer> gens) {
        // Ensure the map being set is also thread-safe if it's going to be modified later
        playerGens.put(player, new ConcurrentHashMap<>(gens));
    }

    public void clearPlayerGens(UUID player) {
        playerGens.remove(player);
    }
}
