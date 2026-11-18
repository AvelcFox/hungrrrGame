package com.avelc.cgc.games.hungergames.mechanics;

import com.avelc.cgc.core.players.GameParticipant;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.core.teams.GameTeam;
import com.avelc.cgc.games.hungergames.configuration.HGConfig;
import com.avelc.cgc.shared.models.Vector3d;
import com.avelc.cgc.shared.utilities.Preconditions;

import java.util.Optional;
import java.util.UUID;

public class CompassMechanic {
    private final GameSession session;
    private final HGConfig config;

    public CompassMechanic(GameSession session, HGConfig config) {
        this.session = Preconditions.checkNotNull(session, "session cannot be null");
        this.config = Preconditions.checkNotNull(config, "config cannot be null");
    }

    public Vector3d getTargetLocation(UUID playerId) {
        Vector3d fallbackCenter = new Vector3d(config.getCenterX(), 64.0, config.getCenterZ());
        if (playerId == null) return fallbackCenter;

        Optional<GameTeam> teamOpt = session.getTeamManager().getPlayerTeam(playerId);
        if (teamOpt.isEmpty()) {
            return fallbackCenter;
        }

        GameTeam team = teamOpt.get();
        if (team.hasLeader()) {
            UUID leaderId = team.getLeaderId();
            if (leaderId.equals(playerId)) {
                // Leader points to center
                return fallbackCenter;
            }
            Optional<GameParticipant> leaderOpt = session.getPlayerManager().getParticipant(leaderId);
            if (leaderOpt.isPresent() && leaderOpt.get().getPosition() != null) {
                return leaderOpt.get().getPosition();
            }
        }

        // Leader is dead or missing -> point to arena center
        return fallbackCenter;
    }
}
