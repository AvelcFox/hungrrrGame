package com.avelc.cgc.games.hungergames.phases;

import com.avelc.cgc.core.api.GamePhase;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.games.hungergames.configuration.HGConfig;
import com.avelc.cgc.games.hungergames.events.HGBorderShrinkEvent;
import com.avelc.cgc.shared.utilities.Preconditions;

public class HGSuddenDeathPhase implements GamePhase {
    private final HGConfig config;

    public HGSuddenDeathPhase(HGConfig config) {
        this.config = Preconditions.checkNotNull(config, "config cannot be null");
    }

    @Override
    public String getName() {
        return "Судная ночь";
    }

    @Override
    public int getDurationTicks() {
        return Integer.MAX_VALUE;
    }

    @Override
    public boolean isIndefinite() {
        return true;
    }

    @Override
    public void onStart(GameSession session) {
        session.getGameState().setProperty("respawn_allowed", false);
        session.getEventBus().dispatch(new HGBorderShrinkEvent(
                session.getId(),
                config.getEndBorderSize(),
                config.getShrinkDurationSeconds()
        ));
    }
}
