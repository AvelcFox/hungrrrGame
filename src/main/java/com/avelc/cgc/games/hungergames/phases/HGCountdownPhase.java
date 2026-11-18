package com.avelc.cgc.games.hungergames.phases;

import com.avelc.cgc.core.api.GamePhase;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.games.hungergames.configuration.HGConfig;
import com.avelc.cgc.shared.utilities.Preconditions;

public class HGCountdownPhase implements GamePhase {
    private final HGConfig config;

    public HGCountdownPhase(HGConfig config) {
        this.config = Preconditions.checkNotNull(config, "config cannot be null");
    }

    @Override
    public String getName() {
        return "Подготовка";
    }

    @Override
    public int getDurationTicks() {
        return config.getCountdownSeconds() * 20;
    }

    @Override
    public boolean isIndefinite() {
        return false;
    }

    @Override
    public void onStart(GameSession session) {
        session.getGameState().setProperty("pvp_enabled", false);
        session.getGameState().setProperty("nether_allowed", false);
        session.getGameState().setProperty("keep_inventory", true);
        session.getGameState().setProperty("respawn_allowed", true);
    }
}
