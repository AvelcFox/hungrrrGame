package com.avelc.cgc.modules.replay.visual;

import com.avelc.cgc.modules.replay.api.PlaybackState;

import java.util.Collection;
import java.util.Map;

public interface VisualReplayListener {
    void onActorSpawn(VisualActor actor);
    void onActorMove(VisualActor actor);
    void onActorDespawn(int entityId);
    void onBlockChange(int x, int y, int z, String blockId);
    void onAnimation(int entityId, int animationId);
    void onWorldReset(Map<String, String> blocks, Collection<VisualActor> actors);
    void onTimeUpdate(long timestampMs);
    void onStateChange(PlaybackState state);
}
