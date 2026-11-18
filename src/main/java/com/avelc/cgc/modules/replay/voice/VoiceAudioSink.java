package com.avelc.cgc.modules.replay.voice;

import java.util.UUID;

public interface VoiceAudioSink {
    void playVoiceFrame(UUID playerUuid, String playerName, boolean whispering, float volume, byte[] opusData);
}
