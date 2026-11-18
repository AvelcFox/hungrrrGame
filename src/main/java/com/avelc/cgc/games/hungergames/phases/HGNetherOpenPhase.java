package com.avelc.cgc.games.hungergames.phases;

import com.avelc.cgc.core.api.GamePhase;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.games.hungergames.configuration.HGConfig;
import com.avelc.cgc.shared.utilities.Preconditions;

public class HGNetherOpenPhase implements GamePhase {
    private final HGConfig config;

    public HGNetherOpenPhase(HGConfig config) {
        this.config = Preconditions.checkNotNull(config, "config cannot be null");
    }

    @Override
    public String getName() {
        return "Ад открыт";
    }

    @Override
    public int getDurationTicks() {
        return config.getNetherOpenSeconds() * 20;
    }

    @Override
    public boolean isIndefinite() {
        return false;
    }

    @Override
    public void onStart(GameSession session) {
        session.getGameState().setProperty("nether_allowed", true);
    }
}
