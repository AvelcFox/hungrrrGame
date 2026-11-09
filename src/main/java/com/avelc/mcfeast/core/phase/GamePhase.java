package com.avelc.mcfeast.core.phase;

import com.avelc.mcfeast.core.game.Game;

public interface GamePhase {
    String getName();

    int getDurationTicks();

    boolean isIndefinite();

    void onStart(Game game);

    void onTick(Game game, int ticksRemaining);

    void onEnd(Game game);
}
