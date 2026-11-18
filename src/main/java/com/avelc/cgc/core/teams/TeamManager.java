package com.avelc.cgc.core.teams;

import com.avelc.cgc.shared.utilities.Preconditions;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class TeamManager {
    private final Map<String, GameTeam> teams = new ConcurrentHashMap<>();

    public void registerTeam(GameTeam team) {
        Preconditions.checkNotNull(team, "team cannot be null");
        teams.put(team.getId().toLowerCase(Locale.ROOT), team);
    }

    public GameTeam unregisterTeam(String id) {
        if (id == null) return null;
        return teams.remove(id.toLowerCase(Locale.ROOT));
    }

    public Optional<GameTeam> getTeam(String id) {
        if (id == null) return Optional.empty();
        return Optional.ofNullable(teams.get(id.toLowerCase(Locale.ROOT)));
    }

    public Optional<GameTeam> getPlayerTeam(UUID playerId) {
        if (playerId == null) return Optional.empty();
        for (GameTeam team : teams.values()) {
            if (team.hasMember(playerId)) {
                return Optional.of(team);
            }
        }
        return Optional.empty();
    }

    public Collection<GameTeam> getAllTeams() {
        return Collections.unmodifiableCollection(teams.values());
    }

    public List<GameTeam> getActiveTeams() {
        return teams.values().stream()
                .filter(t -> t.getState() == TeamState.ACTIVE)
                .collect(Collectors.toList());
    }

    public void clear() {
        teams.clear();
    }
}
