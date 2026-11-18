package com.avelc.cgc.core.teams;

import com.avelc.cgc.shared.contracts.Identifiable;
import com.avelc.cgc.shared.models.GameColor;
import com.avelc.cgc.shared.models.Vector3d;
import com.avelc.cgc.shared.utilities.Preconditions;

import java.io.Serializable;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class GameTeam implements Identifiable<String>, Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private volatile String name;
    private volatile GameColor color;
    private final Set<UUID> members = ConcurrentHashMap.newKeySet();
    private volatile UUID leaderId;
    private volatile TeamState state = TeamState.ACTIVE;
    private volatile int maxSize = 4;
    private final List<Vector3d> spawnPoints = new CopyOnWriteArrayList<>();

    public GameTeam(String id, String name, GameColor color) {
        this.id = Preconditions.checkNotNull(id, "team id cannot be null").toLowerCase(Locale.ROOT);
        this.name = Preconditions.checkNotNull(name, "team name cannot be null");
        this.color = color != null ? color : GameColor.WHITE;
    }

    @Override
    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = Preconditions.checkNotNull(name, "name cannot be null");
    }

    public GameColor getColor() {
        return color;
    }

    public void setColor(GameColor color) {
        this.color = color != null ? color : GameColor.WHITE;
    }

    public Set<UUID> getMembers() {
        return Collections.unmodifiableSet(members);
    }

    public boolean addMember(UUID playerId) {
        Preconditions.checkNotNull(playerId, "playerId cannot be null");
        if (members.size() >= maxSize) {
            return false;
        }
        boolean added = members.add(playerId);
        if (added && leaderId == null) {
            leaderId = playerId;
        }
        return added;
    }

    public boolean removeMember(UUID playerId) {
        if (playerId == null) return false;
        boolean removed = members.remove(playerId);
        if (removed && playerId.equals(leaderId)) {
            leaderId = null;
        }
        return removed;
    }

    public boolean hasMember(UUID playerId) {
        return playerId != null && members.contains(playerId);
    }

    public UUID getLeaderId() {
        return leaderId;
    }

    public void setLeaderId(UUID leaderId) {
        if (leaderId != null && !members.contains(leaderId)) {
            throw new IllegalArgumentException("Leader must be a member of the team");
        }
        this.leaderId = leaderId;
    }

    public boolean hasLeader() {
        return leaderId != null && members.contains(leaderId);
    }

    public boolean isLeader(UUID playerId) {
        return leaderId != null && leaderId.equals(playerId);
    }

    public TeamState getState() {
        return state;
    }

    public void setState(TeamState state) {
        this.state = Preconditions.checkNotNull(state, "state cannot be null");
    }

    public int getMaxSize() {
        return maxSize;
    }

    public void setMaxSize(int maxSize) {
        this.maxSize = Math.max(1, maxSize);
    }

    public List<Vector3d> getSpawnPoints() {
        return Collections.unmodifiableList(spawnPoints);
    }

    public void addSpawnPoint(Vector3d spawn) {
        if (spawn != null) {
            spawnPoints.add(spawn);
        }
    }

    public void setSpawnPoint(int index, Vector3d spawn) {
        if (spawn == null) return;
        while (spawnPoints.size() <= index) {
            spawnPoints.add(Vector3d.ZERO);
        }
        spawnPoints.set(index, spawn);
    }

    public Vector3d getSpawnPoint(int index) {
        if (index >= 0 && index < spawnPoints.size()) {
            return spawnPoints.get(index);
        }
        return spawnPoints.isEmpty() ? Vector3d.ZERO : spawnPoints.get(0);
    }

    public void clearSpawnPoints() {
        spawnPoints.clear();
    }

    public int getMemberCount() {
        return members.size();
    }

    @Override
    public String toString() {
        return "GameTeam{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", color=" + color +
                ", members=" + members.size() +
                ", leader=" + leaderId +
                ", state=" + state +
                '}';
    }
}
