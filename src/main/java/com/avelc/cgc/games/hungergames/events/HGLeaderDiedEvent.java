package com.avelc.cgc.games.hungergames.events;

import com.avelc.cgc.core.events.GameEvent;

import java.util.UUID;

public class HGLeaderDiedEvent extends GameEvent {
    private final String teamId;
    private final UUID leaderId;
    private final String leaderName;

    public HGLeaderDiedEvent(String sessionId, String teamId, UUID leaderId, String leaderName) {
        super(sessionId);
        this.teamId = teamId;
        this.leaderId = leaderId;
        this.leaderName = leaderName;
    }

    public String getTeamId() {
        return teamId;
    }

    public UUID getLeaderId() {
        return leaderId;
    }

    public String getLeaderName() {
        return leaderName;
    }
}
