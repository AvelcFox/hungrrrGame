package com.avelc.cgc.games.hungergames.phases;

import com.avelc.cgc.core.api.GamePhase;
import com.avelc.cgc.core.events.standard.PlayerEliminatedEvent;
import com.avelc.cgc.core.players.GameParticipant;
import com.avelc.cgc.core.players.ParticipantState;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.games.hungergames.configuration.HGConfig;
import com.avelc.cgc.shared.utilities.Preconditions;

public class HGPreSuddenDeathPhase implements GamePhase {
    private final HGConfig config;

    public HGPreSuddenDeathPhase(HGConfig config) {
        this.config = Preconditions.checkNotNull(config, "config cannot be null");
    }

    @Override
    public String getName() {
        return "Закрытие Ада";
    }

    @Override
    public int getDurationTicks() {
        return config.getPreSuddenDeathSeconds() * 20;
    }

    @Override
    public boolean isIndefinite() {
        return false;
    }

    @Override
    public void onStart(GameSession session) {
        session.getGameState().setProperty("nether_allowed", false);

        // Eliminate any alive players located in the nether
        for (GameParticipant p : session.getPlayerManager().getAllParticipants()) {
            if (p.getState() == ParticipantState.ALIVE) {
                Boolean inNether = p.getMetadata("in_nether", Boolean.class);
                if (Boolean.TRUE.equals(inNether)) {
                    p.setState(ParticipantState.SPECTATING);
                    session.getEventBus().dispatch(new PlayerEliminatedEvent(
                            session.getId(), p.getId(), p.getTeamId(), "Trapped in Nether after closure"
                    ));
                }
            }
        }
    }
}
