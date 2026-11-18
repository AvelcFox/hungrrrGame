package com.avelc.cgc.games.hungergames.phases;

import com.avelc.cgc.core.api.GamePhase;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.games.hungergames.configuration.HGConfig;
import com.avelc.cgc.shared.utilities.Preconditions;

public class HGPvPPhase implements GamePhase {
    private final HGConfig config;

    public HGPvPPhase(HGConfig config) {
        this.config = Preconditions.checkNotNull(config, "config cannot be null");
    }

    @Override
    public String getName() {
        return "PvP Включено";
    }

    @Override
    public int getDurationTicks() {
        return config.getPvPSeconds() * 20;
    }

    @Override
    public boolean isIndefinite() {
        return false;
    }

    @Override
    public void onStart(GameSession session) {
        session.getGameState().setProperty("pvp_enabled", true);
        session.getGameState().setProperty("keep_inventory", false);
    }
}
