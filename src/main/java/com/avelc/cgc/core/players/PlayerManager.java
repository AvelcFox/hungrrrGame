package com.avelc.cgc.core.players;

import com.avelc.cgc.shared.utilities.Preconditions;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

public class PlayerManager {
    private final Map<UUID, GameParticipant> participants = new ConcurrentHashMap<>();

    public void registerParticipant(GameParticipant participant) {
        Preconditions.checkNotNull(participant, "participant cannot be null");
        participants.put(participant.getId(), participant);
    }

    public GameParticipant unregisterParticipant(UUID id) {
        if (id == null) return null;
        return participants.remove(id);
    }

    public Optional<GameParticipant> getParticipant(UUID id) {
        if (id == null) return Optional.empty();
        return Optional.ofNullable(participants.get(id));
    }

    public Optional<GameParticipant> getParticipantByName(String name) {
        if (name == null) return Optional.empty();
        return participants.values().stream()
                .filter(p -> p.getName().equalsIgnoreCase(name))
                .findFirst();
    }

    public Collection<GameParticipant> getAllParticipants() {
        return Collections.unmodifiableCollection(participants.values());
    }

    public List<GameParticipant> getParticipantsByState(ParticipantState state) {
        return participants.values().stream()
                .filter(p -> p.getState() == state)
                .collect(Collectors.toList());
    }

    public List<GameParticipant> getParticipantsByTeam(String teamId) {
        if (teamId == null) return Collections.emptyList();
        return participants.values().stream()
                .filter(p -> teamId.equals(p.getTeamId()))
                .collect(Collectors.toList());
    }

    public List<GameParticipant> getAliveParticipants() {
        return participants.values().stream()
                .filter(p -> p.getState() == ParticipantState.ALIVE)
                .collect(Collectors.toList());
    }

    public int getAliveCount() {
        int count = 0;
        for (GameParticipant p : participants.values()) {
            if (p.getState() == ParticipantState.ALIVE) {
                count++;
            }
        }
        return count;
    }

    public int getTotalCount() {
        return participants.size();
    }

    public void clear() {
        participants.clear();
    }
}
