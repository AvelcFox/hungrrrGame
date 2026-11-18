package com.avelc.cgc.modules.replay.api;

import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.modules.replay.model.ReplayMetadata;
import com.avelc.cgc.modules.replay.recording.RecordingSession;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

public interface ReplayService {
    RecordingSession startRecording(GameSession session);
    void stopRecording(String sessionId);
    Optional<RecordingSession> getRecording(String sessionId);

    ReplayController loadReplay(String replayId) throws IOException;
    List<String> listReplayIds();
    Optional<ReplayMetadata> getReplayMetadata(String replayId);
    boolean deleteReplay(String replayId);

    com.avelc.cgc.modules.replay.visual.VisualPlaybackSession startVisualPlayback(String replayId) throws IOException;
    void stopVisualPlayback(String replayId);
    java.nio.file.Path exportToMcpr(String replayId, java.nio.file.Path targetFile) throws IOException;
    boolean validateMcpr(java.nio.file.Path mcprFile) throws IOException;
}
