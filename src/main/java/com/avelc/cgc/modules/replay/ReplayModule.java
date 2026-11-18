package com.avelc.cgc.modules.replay;

import com.avelc.cgc.core.events.EventSubscription;
import com.avelc.cgc.core.events.standard.MatchStartedEvent;
import com.avelc.cgc.core.module.CGCModule;
import com.avelc.cgc.core.module.ModuleContext;
import com.avelc.cgc.core.module.ModuleDescriptor;
import com.avelc.cgc.core.module.ModuleState;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.modules.replay.api.ReplayController;
import com.avelc.cgc.modules.replay.api.ReplayService;
import com.avelc.cgc.modules.replay.model.ReplayMetadata;
import com.avelc.cgc.modules.replay.playback.PlaybackEngine;
import com.avelc.cgc.modules.replay.recording.RecordingConfig;
import com.avelc.cgc.modules.replay.recording.RecordingEngine;
import com.avelc.cgc.modules.replay.recording.RecordingSession;
import com.avelc.cgc.modules.replay.serialization.BinaryReplaySerializer;
import com.avelc.cgc.modules.replay.serialization.ReplaySerializer;
import com.avelc.cgc.modules.replay.storage.FileReplayStorage;
import com.avelc.cgc.modules.replay.storage.ReplayStorage;

import java.io.IOException;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class ReplayModule implements CGCModule, ReplayService {
    private final ModuleDescriptor descriptor;
    private ModuleState state = ModuleState.REGISTERED;

    private ModuleContext context;
    private ReplayStorage storage;
    private ReplaySerializer serializer;
    private RecordingEngine recordingEngine;
    private PlaybackEngine playbackEngine;
    private com.avelc.cgc.modules.replay.visual.VisualPlaybackEngine visualPlaybackEngine;
    private com.avelc.cgc.modules.replay.export.mcpr.McprExporter mcprExporter;
    private com.avelc.cgc.modules.replay.voice.VoiceStorage voiceStorage;
    private com.avelc.cgc.modules.replay.voice.VoiceRecordingEngine voiceRecordingEngine;
    private EventSubscription matchStartSubscription;

    public ReplayModule() {
        this.descriptor = new ModuleDescriptor("replay", "Replay Module", "1.0.0", Collections.emptyList());
    }

    @Override
    public ModuleDescriptor getDescriptor() {
        return descriptor;
    }

    @Override
    public ModuleState getState() {
        return state;
    }

    @Override
    public void onRegister(ModuleContext context) {
        this.context = context;
        this.state = ModuleState.REGISTERED;
    }

    @Override
    public void onInitialize(ModuleContext context) {
        this.context = context;
        String storagePath = context.getCore().getCoreConfig().getReplayStoragePath();
        int snapshotInterval = context.getCore().getCoreConfig().getSnapshotIntervalTicks();

        this.storage = new FileReplayStorage(Paths.get(storagePath));
        this.serializer = new BinaryReplaySerializer();
        this.recordingEngine = new RecordingEngine(storage, serializer, new RecordingConfig(snapshotInterval, 10000, true));
        this.playbackEngine = new PlaybackEngine(storage, serializer);
        this.visualPlaybackEngine = new com.avelc.cgc.modules.replay.visual.VisualPlaybackEngine(this);
        this.mcprExporter = new com.avelc.cgc.modules.replay.export.mcpr.McprExporter(storage, serializer);
        this.voiceStorage = new com.avelc.cgc.modules.replay.voice.VoiceStorage(Paths.get(storagePath));
        this.voiceRecordingEngine = new com.avelc.cgc.modules.replay.voice.VoiceRecordingEngine(voiceStorage);
        this.voiceRecordingEngine.setEnabled(context.getCore().getCoreConfig().isVoiceRecordingEnabled());

        this.state = ModuleState.INITIALIZED;
    }

    @Override
    public void onActivate(ModuleContext context) {
        // Auto-record sessions when they start
        if (context.getCore().getCoreConfig().isReplayEnabled()) {
            this.matchStartSubscription = context.getEventBus().subscribe(MatchStartedEvent.class, e -> {
                Optional<GameSession> sessionOpt = context.getCore().getSessionManager().getSession(e.getSessionId());
                sessionOpt.ifPresent(this::startRecording);
            });
        }

        // Hook tick into core scheduler
        context.getCore().getScheduler().runPeriodic(() -> {
            if (recordingEngine != null) recordingEngine.tick();
            if (playbackEngine != null) playbackEngine.tick();
            if (visualPlaybackEngine != null) visualPlaybackEngine.tick();
        }, 0, 1);

        this.state = ModuleState.ACTIVE;
    }

    @Override
    public void onStop(ModuleContext context) {
        if (matchStartSubscription != null) {
            matchStartSubscription.unsubscribe();
            matchStartSubscription = null;
        }
        if (recordingEngine != null) {
            recordingEngine.cleanup();
        }
        if (voiceRecordingEngine != null) {
            voiceRecordingEngine.cleanup();
        }
        if (playbackEngine != null) {
            playbackEngine.cleanup();
        }
        if (visualPlaybackEngine != null) {
            visualPlaybackEngine.cleanup();
        }
        this.state = ModuleState.STOPPED;
    }

    @Override
    public void onUnload(ModuleContext context) {
        this.state = ModuleState.STOPPED;
    }

    @Override
    public RecordingSession startRecording(GameSession session) {
        if (recordingEngine == null) {
            throw new IllegalStateException("Replay module is not initialized");
        }
        if (voiceRecordingEngine != null && context != null && context.getCore().getCoreConfig().isVoiceRecordingEnabled()) {
            voiceRecordingEngine.startRecording(session.getId(), System.currentTimeMillis());
        }
        return recordingEngine.startRecording(session);
    }

    @Override
    public void stopRecording(String sessionId) {
        if (voiceRecordingEngine != null) {
            voiceRecordingEngine.stopRecording(sessionId);
        }
        if (recordingEngine != null) {
            recordingEngine.stopRecording(sessionId);
        }
    }

    @Override
    public Optional<RecordingSession> getRecording(String sessionId) {
        if (recordingEngine == null) return Optional.empty();
        return recordingEngine.getRecording(sessionId);
    }

    @Override
    public ReplayController loadReplay(String replayId) throws IOException {
        if (playbackEngine == null) {
            throw new IllegalStateException("Replay module is not initialized");
        }
        return playbackEngine.loadReplay(replayId);
    }

    @Override
    public List<String> listReplayIds() {
        return storage != null ? storage.listReplayIds() : Collections.emptyList();
    }

    @Override
    public Optional<ReplayMetadata> getReplayMetadata(String replayId) {
        return storage != null ? storage.loadMetadata(replayId) : Optional.empty();
    }

    @Override
    public boolean deleteReplay(String replayId) {
        if (voiceStorage != null) {
            voiceStorage.deleteVoice(replayId);
        }
        return storage != null && storage.deleteReplay(replayId);
    }

    @Override
    public com.avelc.cgc.modules.replay.visual.VisualPlaybackSession startVisualPlayback(String replayId) throws IOException {
        if (visualPlaybackEngine == null) {
            throw new IllegalStateException("Replay module is not initialized");
        }
        com.avelc.cgc.modules.replay.visual.VisualPlaybackSession session = visualPlaybackEngine.startVisualPlayback(replayId);
        if (voiceStorage != null && voiceStorage.exists(replayId)) {
            loadVoicePlayback(replayId).ifPresent(session::setVoiceController);
        }
        return session;
    }

    public Optional<com.avelc.cgc.modules.replay.voice.VoicePlaybackController> loadVoicePlayback(String replayId) throws IOException {
        if (voiceStorage != null && voiceStorage.exists(replayId)) {
            var timelineOpt = voiceStorage.loadVoice(replayId);
            if (timelineOpt.isPresent()) {
                return Optional.of(new com.avelc.cgc.modules.replay.voice.VoicePlaybackController(timelineOpt.get()));
            }
        }
        return Optional.empty();
    }

    public com.avelc.cgc.modules.replay.voice.VoiceRecordingEngine getVoiceRecordingEngine() {
        return voiceRecordingEngine;
    }

    public com.avelc.cgc.modules.replay.voice.VoiceStorage getVoiceStorage() {
        return voiceStorage;
    }

    @Override
    public void stopVisualPlayback(String replayId) {
        if (visualPlaybackEngine != null) {
            visualPlaybackEngine.stopVisualPlayback(replayId);
        }
    }

    @Override
    public java.nio.file.Path exportToMcpr(String replayId, java.nio.file.Path targetFile) throws IOException {
        if (mcprExporter == null) {
            throw new IllegalStateException("Replay module is not initialized");
        }
        return mcprExporter.export(replayId, targetFile);
    }

    @Override
    public boolean validateMcpr(java.nio.file.Path mcprFile) throws IOException {
        return com.avelc.cgc.modules.replay.export.mcpr.McprExporter.validateMcpr(mcprFile);
    }

    public ReplayStorage getStorage() {
        return storage;
    }

    public ReplaySerializer getSerializer() {
        return serializer;
    }
}
