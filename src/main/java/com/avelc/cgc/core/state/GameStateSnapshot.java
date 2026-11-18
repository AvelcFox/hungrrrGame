package com.avelc.cgc.core.state;

import com.avelc.cgc.core.lifecycle.SessionState;
import com.avelc.cgc.core.players.GameParticipant;
import com.avelc.cgc.core.players.ParticipantState;
import com.avelc.cgc.core.teams.GameTeam;
import com.avelc.cgc.core.teams.TeamState;
import com.avelc.cgc.shared.models.GameColor;
import com.avelc.cgc.shared.models.Vector3d;

import java.io.Serializable;
import java.util.*;

public class GameStateSnapshot implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String sessionId;
    private final long timestamp;
    private final long sequenceNumber;
    private final SessionState lifecycleState;
    private final String currentPhaseName;
    private final int phaseTicksRemaining;
    private final Map<UUID, ParticipantSnapshot> participants;
    private final Map<String, TeamSnapshot> teams;
    private final Map<String, Serializable> properties;

    public GameStateSnapshot(String sessionId, long timestamp, long sequenceNumber,
                             SessionState lifecycleState, String currentPhaseName, int phaseTicksRemaining,
                             Map<UUID, ParticipantSnapshot> participants,
                             Map<String, TeamSnapshot> teams,
                             Map<String, Serializable> properties) {
        this.sessionId = sessionId;
        this.timestamp = timestamp;
        this.sequenceNumber = sequenceNumber;
        this.lifecycleState = lifecycleState;
        this.currentPhaseName = currentPhaseName;
        this.phaseTicksRemaining = phaseTicksRemaining;
        this.participants = participants != null ? new HashMap<>(participants) : Collections.emptyMap();
        this.teams = teams != null ? new HashMap<>(teams) : Collections.emptyMap();
        this.properties = properties != null ? new HashMap<>(properties) : Collections.emptyMap();
    }

    public String getSessionId() {
        return sessionId;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public long getSequenceNumber() {
        return sequenceNumber;
    }

    public SessionState getLifecycleState() {
        return lifecycleState;
    }

    public String getCurrentPhaseName() {
        return currentPhaseName;
    }

    public int getPhaseTicksRemaining() {
        return phaseTicksRemaining;
    }

    public Map<UUID, ParticipantSnapshot> getParticipants() {
        return Collections.unmodifiableMap(participants);
    }

    public Map<String, TeamSnapshot> getTeams() {
        return Collections.unmodifiableMap(teams);
    }

    public Map<String, Serializable> getProperties() {
        return Collections.unmodifiableMap(properties);
    }

    public Serializable getProperty(String key) {
        return properties.get(key);
    }

    public static class ParticipantSnapshot implements Serializable {
        private static final long serialVersionUID = 1L;

        private final UUID id;
        private final String name;
        private final ParticipantState state;
        private final String teamId;
        private final Vector3d position;
        private final int kills;
        private final int deaths;
        private final int score;

        public ParticipantSnapshot(GameParticipant p) {
            this.id = p.getId();
            this.name = p.getName();
            this.state = p.getState();
            this.teamId = p.getTeamId();
            this.position = p.getPosition();
            this.kills = p.getStats().getKills();
            this.deaths = p.getStats().getDeaths();
            this.score = p.getStats().getScore();
        }

        public ParticipantSnapshot(UUID id, String name, ParticipantState state, String teamId,
                                   Vector3d position, int kills, int deaths, int score) {
            this.id = id;
            this.name = name;
            this.state = state;
            this.teamId = teamId;
            this.position = position;
            this.kills = kills;
            this.deaths = deaths;
            this.score = score;
        }

        public UUID getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public ParticipantState getState() {
            return state;
        }

        public String getTeamId() {
            return teamId;
        }

        public Vector3d getPosition() {
            return position;
        }

        public int getKills() {
            return kills;
        }

        public int getDeaths() {
            return deaths;
        }

        public int getScore() {
            return score;
        }
    }

    public static class TeamSnapshot implements Serializable {
        private static final long serialVersionUID = 1L;

        private final String id;
        private final String name;
        private final GameColor color;
        private final UUID leaderId;
        private final TeamState state;
        private final Set<UUID> members;

        public TeamSnapshot(GameTeam t) {
            this.id = t.getId();
            this.name = t.getName();
            this.color = t.getColor();
            this.leaderId = t.getLeaderId();
            this.state = t.getState();
            this.members = new HashSet<>(t.getMembers());
        }

        public TeamSnapshot(String id, String name, GameColor color, UUID leaderId, TeamState state, Set<UUID> members) {
            this.id = id;
            this.name = name;
            this.color = color;
            this.leaderId = leaderId;
            this.state = state;
            this.members = members != null ? new HashSet<>(members) : Collections.emptySet();
        }

        public String getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        public GameColor getColor() {
            return color;
        }

        public UUID getLeaderId() {
            return leaderId;
        }

        public TeamState getState() {
            return state;
        }

        public Set<UUID> getMembers() {
            return Collections.unmodifiableSet(members);
        }
    }
}
