package com.avelc.cgc.core.events.world;

import com.avelc.cgc.core.events.GameEvent;
import com.avelc.cgc.shared.models.Vector3d;

public class WorldSoundEvent extends GameEvent {
    private final String soundId;
    private final Vector3d position;
    private final float volume;
    private final float pitch;

    public WorldSoundEvent(String sessionId, String soundId, Vector3d position, float volume, float pitch) {
        super(sessionId);
        this.soundId = soundId;
        this.position = position;
        this.volume = volume;
        this.pitch = pitch;
    }

    public String getSoundId() {
        return soundId;
    }

    public Vector3d getPosition() {
        return position;
    }

    public float getVolume() {
        return volume;
    }

    public float getPitch() {
        return pitch;
    }
}
