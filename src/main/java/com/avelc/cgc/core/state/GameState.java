package com.avelc.cgc.core.state;

import com.avelc.cgc.core.lifecycle.SessionLifecycle;
import com.avelc.cgc.core.players.GameParticipant;
import com.avelc.cgc.core.players.PlayerManager;
import com.avelc.cgc.core.teams.GameTeam;
import com.avelc.cgc.core.teams.TeamManager;
import com.avelc.cgc.shared.utilities.IdGenerator;
import com.avelc.cgc.shared.utilities.Preconditions;

import java.io.Serializable;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class GameState {
    private final String sessionId;
    private final Map<String, Serializable> properties = new ConcurrentHashMap<>();

    public GameState(String sessionId) {
        this.sessionId = Preconditions.checkNotNull(sessionId, "sessionId cannot be null");
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setProperty(String key, Serializable value) {
        if (value == null) {
            properties.remove(key);
        } else {
            properties.put(key, value);
        }
    }

    public Serializable getProperty(String key) {
        return properties.get(key);
    }

    @SuppressWarnings("unchecked")
    public <T extends Serializable> T getProperty(String key, Class<T> clazz) {
        Serializable val = properties.get(key);
        if (clazz.isInstance(val)) {
            return (T) val;
        }
        return null;
    }

    public boolean hasProperty(String key) {
        return properties.containsKey(key);
    }

    public Map<String, Serializable> getAllProperties() {
        return new ConcurrentHashMap<>(properties);
    }

    public GameStateSnapshot captureSnapshot(SessionLifecycle lifecycle,
                                             PlayerManager playerManager,
                                             TeamManager teamManager,
                                             String currentPhaseName,
                                             int phaseTicksRemaining) {
        long now = System.currentTimeMillis();
        long seq = IdGenerator.nextSequenceNumber();

        Map<UUID, GameStateSnapshot.ParticipantSnapshot> pSnaps = new HashMap<>();
        if (playerManager != null) {
            for (GameParticipant p : playerManager.getAllParticipants()) {
                pSnaps.put(p.getId(), new GameStateSnapshot.ParticipantSnapshot(p));
            }
        }

        Map<String, GameStateSnapshot.TeamSnapshot> tSnaps = new HashMap<>();
        if (teamManager != null) {
            for (GameTeam t : teamManager.getAllTeams()) {
                tSnaps.put(t.getId(), new GameStateSnapshot.TeamSnapshot(t));
            }
        }

        return new GameStateSnapshot(
                sessionId,
                now,
                seq,
                lifecycle != null ? lifecycle.getState() : null,
                currentPhaseName != null ? currentPhaseName : "",
                phaseTicksRemaining,
                pSnaps,
                tSnaps,
                new HashMap<>(properties)
        );
    }

    public void restoreFromSnapshot(GameStateSnapshot snapshot,
                                    PlayerManager playerManager,
                                    TeamManager teamManager) {
        if (snapshot == null) return;

        properties.clear();
        properties.putAll(snapshot.getProperties());

        if (playerManager != null) {
            for (Map.Entry<UUID, GameStateSnapshot.ParticipantSnapshot> entry : snapshot.getParticipants().entrySet()) {
                GameStateSnapshot.ParticipantSnapshot ps = entry.getValue();
                Optional<GameParticipant> opt = playerManager.getParticipant(ps.getId());
                GameParticipant p;
                if (opt.isPresent()) {
                    p = opt.get();
                } else {
                    p = new GameParticipant(ps.getId(), ps.getName());
                    playerManager.registerParticipant(p);
                }
                p.setState(ps.getState());
                p.setTeamId(ps.getTeamId());
                p.setPosition(ps.getPosition());
                p.getStats().reset();
                for (int i = 0; i < ps.getKills(); i++) p.getStats().incrementKills();
                for (int i = 0; i < ps.getDeaths(); i++) p.getStats().incrementDeaths();
                p.getStats().addScore(ps.getScore());
            }
        }

        if (teamManager != null) {
            for (Map.Entry<String, GameStateSnapshot.TeamSnapshot> entry : snapshot.getTeams().entrySet()) {
                GameStateSnapshot.TeamSnapshot ts = entry.getValue();
                Optional<GameTeam> opt = teamManager.getTeam(ts.getId());
                GameTeam team;
                if (opt.isPresent()) {
                    team = opt.get();
                } else {
                    team = new GameTeam(ts.getId(), ts.getName(), ts.getColor());
                    teamManager.registerTeam(team);
                }
                team.setName(ts.getName());
                team.setColor(ts.getColor());
                team.setState(ts.getState());
                for (UUID member : ts.getMembers()) {
                    team.addMember(member);
                }
                if (ts.getLeaderId() != null) {
                    team.setLeaderId(ts.getLeaderId());
                }
            }
        }
    }

    public void clear() {
        properties.clear();
    }
}
