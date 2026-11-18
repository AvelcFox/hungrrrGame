package com.avelc.cgc.modules.replay.visual;

import com.avelc.cgc.modules.replay.api.ReplayController;
import com.avelc.cgc.modules.replay.api.ReplayService;
import com.avelc.cgc.shared.contracts.Cleanable;
import com.avelc.cgc.shared.contracts.Tickable;
import com.avelc.cgc.shared.utilities.Preconditions;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class VisualPlaybackEngine implements Tickable, Cleanable {
    private final ReplayService replayService;
    private final Map<String, VisualPlaybackSession> activeSessions = new ConcurrentHashMap<>();

    public VisualPlaybackEngine(ReplayService replayService) {
        this.replayService = Preconditions.checkNotNull(replayService, "replayService cannot be null");
    }

    public synchronized VisualPlaybackSession startVisualPlayback(String replayId) throws IOException {
        Preconditions.checkNotNull(replayId, "replayId cannot be null");
        VisualPlaybackSession existing = activeSessions.get(replayId);
        if (existing != null) {
            return existing;
        }

        ReplayController controller = replayService.loadReplay(replayId);
        VisualPlaybackSession session = new VisualPlaybackSession(controller.getContext(), controller);
        activeSessions.put(replayId, session);
        return session;
    }

    public Optional<VisualPlaybackSession> getVisualSession(String replayId) {
        if (replayId == null) return Optional.empty();
        return Optional.ofNullable(activeSessions.get(replayId));
    }

    public synchronized void stopVisualPlayback(String replayId) {
        VisualPlaybackSession session = activeSessions.remove(replayId);
        if (session != null) {
            session.getController().stop();
            session.cleanup();
        }
    }

    @Override
    public void tick() {
        for (VisualPlaybackSession s : activeSessions.values()) {
            s.tick();
        }
    }

    @Override
    public void cleanup() {
        for (VisualPlaybackSession s : activeSessions.values()) {
            s.getController().stop();
            s.cleanup();
        }
        activeSessions.clear();
    }
}
