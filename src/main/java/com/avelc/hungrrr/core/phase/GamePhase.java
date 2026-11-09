package com.avelc.hungrrr.core.phase;

import com.avelc.hungrrr.core.game.Game;

public interface GamePhase {
    String getName();

    int getDurationTicks();

    boolean isIndefinite();

    void onStart(Game game);

    void onTick(Game game, int ticksRemaining);

    void onEnd(Game game);
}
