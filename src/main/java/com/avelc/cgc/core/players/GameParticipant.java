package com.avelc.cgc.core.players;

import com.avelc.cgc.shared.contracts.Identifiable;
import com.avelc.cgc.shared.models.Vector3d;
import com.avelc.cgc.shared.utilities.Preconditions;

import java.io.Serializable;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class GameParticipant implements Identifiable<UUID>, Serializable {
    private static final long serialVersionUID = 1L;

    private final UUID id;
    private final String name;
    private volatile ParticipantState state;
    private volatile String teamId;
    private final PlayerStats stats;
    private volatile Vector3d position;
    private volatile boolean connected;
    private final Map<String, Object> metadata = new ConcurrentHashMap<>();

    public GameParticipant(UUID id, String name) {
        this.id = Preconditions.checkNotNull(id, "id cannot be null");
        this.name = Preconditions.checkNotNull(name, "name cannot be null");
        this.state = ParticipantState.WAITING;
        this.stats = new PlayerStats();
        this.position = Vector3d.ZERO;
        this.connected = true;
    }

    @Override
    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public ParticipantState getState() {
        return state;
    }

    public void setState(ParticipantState state) {
        this.state = Preconditions.checkNotNull(state, "state cannot be null");
    }

    public String getTeamId() {
        return teamId;
    }

    public void setTeamId(String teamId) {
        this.teamId = teamId;
    }

    public PlayerStats getStats() {
        return stats;
    }

    public Vector3d getPosition() {
        return position;
    }

    public void setPosition(Vector3d position) {
        this.position = position != null ? position : Vector3d.ZERO;
    }

    public boolean isConnected() {
        return connected;
    }

    public void setConnected(boolean connected) {
        this.connected = connected;
    }

    public void setMetadata(String key, Object value) {
        if (value == null) {
            metadata.remove(key);
        } else {
            metadata.put(key, value);
        }
    }

    public Object getMetadata(String key) {
        return metadata.get(key);
    }

    @SuppressWarnings("unchecked")
    public <T> T getMetadata(String key, Class<T> clazz) {
        Object val = metadata.get(key);
        if (clazz.isInstance(val)) {
            return (T) val;
        }
        return null;
    }

    public Map<String, Object> getAllMetadata() {
        return new ConcurrentHashMap<>(metadata);
    }

    @Override
    public String toString() {
        return "GameParticipant{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", state=" + state +
                ", teamId='" + teamId + '\'' +
                '}';
    }
}
