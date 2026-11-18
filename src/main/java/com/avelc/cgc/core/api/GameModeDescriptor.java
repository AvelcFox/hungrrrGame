package com.avelc.cgc.core.api;

public class GameModeDescriptor {
    private final String id;
    private final String displayName;
    private final String description;
    private final int minPlayers;
    private final int maxPlayers;

    public GameModeDescriptor(String id, String displayName, String description, int minPlayers, int maxPlayers) {
        this.id = id;
        this.displayName = displayName;
        this.description = description;
        this.minPlayers = minPlayers;
        this.maxPlayers = maxPlayers;
    }

    public String getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public int getMinPlayers() {
        return minPlayers;
    }

    public int getMaxPlayers() {
        return maxPlayers;
    }
}
