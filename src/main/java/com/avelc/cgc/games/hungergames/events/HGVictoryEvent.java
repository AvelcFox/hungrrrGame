package com.avelc.cgc.games.hungergames.events;

import com.avelc.cgc.core.events.GameEvent;

public class HGVictoryEvent extends GameEvent {
    private final String winningTeamId;
    private final String winningTeamName;
    private final boolean isDraw;

    public HGVictoryEvent(String sessionId, String winningTeamId, String winningTeamName, boolean isDraw) {
        super(sessionId);
        this.winningTeamId = winningTeamId;
        this.winningTeamName = winningTeamName;
        this.isDraw = isDraw;
    }

    public String getWinningTeamId() {
        return winningTeamId;
    }

    public String getWinningTeamName() {
        return winningTeamName;
    }

    public boolean isDraw() {
        return isDraw;
    }
}
