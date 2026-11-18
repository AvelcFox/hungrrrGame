package com.avelc.cgc.modules.replay.voice;

import com.avelc.cgc.shared.utilities.Preconditions;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

public class VoiceStorage {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static final int VOICE_MAGIC = 0x564F4943; // 'VOIC'
    public static final int CURRENT_VERSION = 1;

    private final Path replaysRoot;

    public VoiceStorage(Path replaysRoot) {
        this.replaysRoot = Preconditions.checkNotNull(replaysRoot, "replaysRoot cannot be null");
    }

    public Path getVoiceDir(String sessionId) {
        return replaysRoot.resolve(sessionId).resolve("voice");
    }

    public Path getTracksDir(String sessionId) {
        return getVoiceDir(sessionId).resolve("tracks");
    }

    public boolean exists(String sessionId) {
        Path manifestPath = getVoiceDir(sessionId).resolve("manifest.json");
        return Files.exists(manifestPath);
    }

    public synchronized void saveVoice(String sessionId, VoiceTimeline timeline, VoiceManifest manifest) throws IOException {
        Preconditions.checkNotNull(sessionId, "sessionId cannot be null");
        Preconditions.checkNotNull(timeline, "timeline cannot be null");
        Preconditions.checkNotNull(manifest, "manifest cannot be null");

        Path voiceDir = getVoiceDir(sessionId);
        Path tracksDir = getTracksDir(sessionId);
        Files.createDirectories(tracksDir);

        // 1. Save tracks
        for (VoiceTrack track : timeline.getAllTracks()) {
            track.sortFrames();
            Path trackFile = tracksDir.resolve(track.getPlayerUuid().toString() + ".opus");
            try (DataOutputStream dos = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(trackFile)))) {
                dos.writeInt(VOICE_MAGIC);
                dos.writeInt(CURRENT_VERSION);
                dos.writeLong(track.getPlayerUuid().getMostSignificantBits());
                dos.writeLong(track.getPlayerUuid().getLeastSignificantBits());
                dos.writeUTF(track.getPlayerName());
                dos.writeInt(track.getFrameCount());

                for (VoiceFrame frame : track.getFrames()) {
                    frame.writeTo(dos);
                }
            }
        }

        // 2. Save manifest.json
        Path manifestPath = voiceDir.resolve("manifest.json");
        String json = GSON.toJson(manifest);
        Files.writeString(manifestPath, json, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }

    public Optional<VoiceManifest> loadManifest(String sessionId) throws IOException {
        Path manifestPath = getVoiceDir(sessionId).resolve("manifest.json");
        if (!Files.exists(manifestPath)) {
            return Optional.empty();
        }
        try (Reader reader = Files.newBufferedReader(manifestPath, StandardCharsets.UTF_8)) {
            VoiceManifest manifest = GSON.fromJson(reader, VoiceManifest.class);
            return Optional.ofNullable(manifest);
        }
    }

    public Optional<VoiceTimeline> loadVoice(String sessionId) throws IOException {
        if (!exists(sessionId)) {
            return Optional.empty();
        }

        VoiceTimeline timeline = new VoiceTimeline(sessionId);
        Path tracksDir = getTracksDir(sessionId);

        if (Files.isDirectory(tracksDir)) {
            try (Stream<Path> stream = Files.list(tracksDir)) {
                for (Path trackFile : stream.filter(p -> p.getFileName().toString().endsWith(".opus")).toList()) {
                    try (DataInputStream dis = new DataInputStream(new BufferedInputStream(Files.newInputStream(trackFile)))) {
                        int magic = dis.readInt();
                        if (magic != VOICE_MAGIC) {
                            throw new IOException("Invalid voice file magic: 0x" + Integer.toHexString(magic));
                        }
                        int version = dis.readInt();
                        if (version > CURRENT_VERSION) {
                            throw new IOException("Unsupported voice file version: " + version);
                        }
                        long msb = dis.readLong();
                        long lsb = dis.readLong();
                        UUID uuid = new UUID(msb, lsb);
                        String name = dis.readUTF();
                        int frameCount = dis.readInt();

                        VoiceTrack track = timeline.getOrCreateTrack(uuid, name);
                        for (int i = 0; i < frameCount; i++) {
                            VoiceFrame frame = VoiceFrame.readFrom(dis);
                            track.addFrame(frame);
                        }
                        track.sortFrames();
                    }
                }
            }
        }

        return Optional.of(timeline);
    }

    public boolean deleteVoice(String sessionId) {
        Path voiceDir = getVoiceDir(sessionId);
        if (!Files.exists(voiceDir)) return false;
        try (Stream<Path> walk = Files.walk(voiceDir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {}
            });
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}
