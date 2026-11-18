package com.avelc.cgc.games.hungergames.mechanics;

import com.avelc.cgc.core.events.standard.PlayerEliminatedEvent;
import com.avelc.cgc.core.events.standard.TeamEliminatedEvent;
import com.avelc.cgc.core.players.GameParticipant;
import com.avelc.cgc.core.players.ParticipantState;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.core.teams.GameTeam;
import com.avelc.cgc.core.teams.TeamState;
import com.avelc.cgc.games.hungergames.configuration.HGConfig;
import com.avelc.cgc.games.hungergames.events.HGLeaderDiedEvent;
import com.avelc.cgc.games.hungergames.events.HGPlayerRespawnedEvent;
import com.avelc.cgc.games.hungergames.events.HGPlayerRespawningEvent;
import com.avelc.cgc.shared.contracts.Tickable;
import com.avelc.cgc.shared.models.Vector3d;
import com.avelc.cgc.shared.utilities.Preconditions;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class LeaderMechanic implements Tickable {
    private final GameSession session;
    private final HGConfig config;
    private final Map<UUID, RespawnTask> pendingRespawns = new ConcurrentHashMap<>();
    private volatile boolean respawnsAllowedGlobally = true;

    public LeaderMechanic(GameSession session, HGConfig config) {
        this.session = Preconditions.checkNotNull(session, "session cannot be null");
        this.config = Preconditions.checkNotNull(config, "config cannot be null");
    }

    public boolean isRespawnsAllowedGlobally() {
        return respawnsAllowedGlobally;
    }

    public void setRespawnsAllowedGlobally(boolean allowed) {
        this.respawnsAllowedGlobally = allowed;
        if (!allowed) {
            cancelAllPendingRespawns();
        }
    }

    public static class RespawnTask {
        public final UUID playerId;
        public final UUID leaderId;
        public int ticksRemaining;

        public RespawnTask(UUID playerId, UUID leaderId, int ticksRemaining) {
            this.playerId = playerId;
            this.leaderId = leaderId;
            this.ticksRemaining = ticksRemaining;
        }
    }

    public void handlePlayerDeath(GameParticipant victim) {
        if (victim == null) return;
        Optional<GameTeam> teamOpt = session.getTeamManager().getPlayerTeam(victim.getId());

        if (teamOpt.isEmpty()) {
            victim.setState(ParticipantState.SPECTATING);
            session.getEventBus().dispatch(new PlayerEliminatedEvent(session.getId(), victim.getId(), null, "No team"));
            return;
        }

        GameTeam team = teamOpt.get();

        if (team.isLeader(victim.getId())) {
            // Leader died!
            team.setLeaderId(null);
            victim.setState(ParticipantState.SPECTATING);

            session.getEventBus().dispatch(new HGLeaderDiedEvent(
                    session.getId(),
                    team.getId(),
                    victim.getId(),
                    victim.getName()
            ));

            cancelTeamRespawns(team);
            checkTeamElimination(team);
        } else {
            // Teammate died
            boolean canRespawn = respawnsAllowedGlobally && team.hasLeader();
            if (canRespawn) {
                victim.setState(ParticipantState.RESPAWNING);
                int ticks = config.getRespawnDelaySeconds() * 20;
                pendingRespawns.put(victim.getId(), new RespawnTask(victim.getId(), team.getLeaderId(), ticks));
                session.getEventBus().dispatch(new HGPlayerRespawningEvent(
                        session.getId(), victim.getId(), team.getId(), config.getRespawnDelaySeconds()
                ));
            } else {
                victim.setState(ParticipantState.SPECTATING);
                session.getEventBus().dispatch(new PlayerEliminatedEvent(
                        session.getId(), victim.getId(), team.getId(), "Leader dead or respawns disabled"
                ));
                checkTeamElimination(team);
            }
        }
    }

    @Override
    public void tick() {
        Iterator<Map.Entry<UUID, RespawnTask>> it = pendingRespawns.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, RespawnTask> entry = it.next();
            RespawnTask task = entry.getValue();
            task.ticksRemaining--;

            Optional<GameParticipant> playerOpt = session.getPlayerManager().getParticipant(task.playerId);
            if (playerOpt.isEmpty()) {
                it.remove();
                continue;
            }
            GameParticipant player = playerOpt.get();

            Optional<GameTeam> teamOpt = session.getTeamManager().getPlayerTeam(player.getId());
            if (teamOpt.isEmpty() || !teamOpt.get().hasLeader() || !teamOpt.get().getLeaderId().equals(task.leaderId)) {
                // Leader died while respawning
                player.setState(ParticipantState.SPECTATING);
                session.getEventBus().dispatch(new PlayerEliminatedEvent(
                        session.getId(), player.getId(), teamOpt.map(GameTeam::getId).orElse(null), "Leader died during respawn"
                ));
                teamOpt.ifPresent(this::checkTeamElimination);
                it.remove();
                continue;
            }

            if (task.ticksRemaining <= 0) {
                it.remove();
                executeRespawn(player, teamOpt.get());
            }
        }
    }

    private void executeRespawn(GameParticipant player, GameTeam team) {
        UUID leaderId = team.getLeaderId();
        Vector3d respawnLoc = Vector3d.ZERO;
        if (leaderId != null) {
            Optional<GameParticipant> leaderOpt = session.getPlayerManager().getParticipant(leaderId);
            if (leaderOpt.isPresent()) {
                respawnLoc = leaderOpt.get().getPosition();
            }
        }

        player.setState(ParticipantState.ALIVE);
        player.setPosition(respawnLoc);
        session.getEventBus().dispatch(new HGPlayerRespawnedEvent(
                session.getId(), player.getId(), team.getId(), respawnLoc
        ));
    }

    public void checkTeamElimination(GameTeam team) {
        if (team.getState() == TeamState.ELIMINATED) return;

        boolean anyAlive = false;
        for (UUID memberId : team.getMembers()) {
            Optional<GameParticipant> pOpt = session.getPlayerManager().getParticipant(memberId);
            if (pOpt.isPresent()) {
                ParticipantState state = pOpt.get().getState();
                if (state == ParticipantState.ALIVE || state == ParticipantState.RESPAWNING) {
                    anyAlive = true;
                    break;
                }
            }
        }

        if (!anyAlive) {
            team.setState(TeamState.ELIMINATED);
            session.getEventBus().dispatch(new TeamEliminatedEvent(session.getId(), team.getId(), team.getName()));
        }
    }

    private void cancelTeamRespawns(GameTeam team) {
        for (UUID memberId : team.getMembers()) {
            RespawnTask task = pendingRespawns.remove(memberId);
            if (task != null) {
                session.getPlayerManager().getParticipant(memberId).ifPresent(p -> {
                    p.setState(ParticipantState.SPECTATING);
                    session.getEventBus().dispatch(new PlayerEliminatedEvent(
                            session.getId(), p.getId(), team.getId(), "Leader died"
                    ));
                });
            }
        }
    }

    public void cancelAllPendingRespawns() {
        for (UUID memberId : pendingRespawns.keySet()) {
            RespawnTask task = pendingRespawns.remove(memberId);
            if (task != null) {
                session.getPlayerManager().getParticipant(memberId).ifPresent(p -> {
                    p.setState(ParticipantState.SPECTATING);
                });
            }
        }
    }

    public Map<UUID, RespawnTask> getPendingRespawns() {
        return Collections.unmodifiableMap(pendingRespawns);
    }
}
