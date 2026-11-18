package com.avelc.cgc.modules.replay.export.mcpr;

import com.avelc.cgc.core.events.GameEvent;
import com.avelc.cgc.core.events.standard.GamePhaseChangedEvent;
import com.avelc.cgc.core.events.standard.MatchEndedEvent;
import com.avelc.cgc.core.events.standard.MatchStartedEvent;
import com.avelc.cgc.core.events.standard.PlayerDiedEvent;
import com.avelc.cgc.core.events.world.BlockChangeEvent;
import com.avelc.cgc.core.events.world.EntityAnimationEvent;
import com.avelc.cgc.core.events.world.EntityDespawnEvent;
import com.avelc.cgc.core.events.world.EntityMoveEvent;
import com.avelc.cgc.core.events.world.EntitySpawnEvent;
import com.avelc.cgc.core.state.GameStateSnapshot;
import com.avelc.cgc.modules.replay.model.RecordedEvent;
import com.avelc.cgc.modules.replay.model.RecordedSnapshot;
import com.avelc.cgc.modules.replay.model.ReplayManifest;
import com.avelc.cgc.modules.replay.model.ReplayMetadata;
import com.avelc.cgc.modules.replay.serialization.CRC32Util;
import com.avelc.cgc.modules.replay.serialization.ReplaySerializer;
import com.avelc.cgc.modules.replay.storage.ReplayStorage;
import com.avelc.cgc.modules.replay.storage.StorageException;
import com.avelc.cgc.shared.models.Vector3d;
import com.avelc.cgc.shared.utilities.Preconditions;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

public class McprExporter {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final ReplayStorage storage;
    private final ReplaySerializer serializer;

    public McprExporter(ReplayStorage storage, ReplaySerializer serializer) {
        this.storage = Preconditions.checkNotNull(storage, "storage cannot be null");
        this.serializer = Preconditions.checkNotNull(serializer, "serializer cannot be null");
    }

    public Path export(String replayId, Path targetMcprFile) throws IOException {
        Preconditions.checkNotNull(replayId, "replayId cannot be null");
        Preconditions.checkNotNull(targetMcprFile, "targetMcprFile cannot be null");

        Optional<ReplayManifest> manifestOpt = storage.loadManifest(replayId);
        if (manifestOpt.isEmpty()) {
            throw new StorageException("Replay not found: " + replayId);
        }
        ReplayManifest manifest = manifestOpt.get();

        Optional<ReplayMetadata> metadataOpt = storage.loadMetadata(replayId);
        if (metadataOpt.isEmpty()) {
            throw new StorageException("Replay metadata missing: " + replayId);
        }
        ReplayMetadata metadata = metadataOpt.get();

        byte[] eventsBytes = storage.loadEvents(replayId);
        List<RecordedEvent> recordedEvents = serializer.deserializeEvents(eventsBytes);

        byte[] snapshotsBytes = storage.loadSnapshots(replayId);
        List<RecordedSnapshot> snapshots = serializer.deserializeSnapshots(snapshotsBytes);

        // 1. Build packets list & markers list
        List<McprPacket> packets = new ArrayList<>();
        List<McprMarker> markers = new ArrayList<>();

        buildPacketsAndMarkers(metadata, recordedEvents, snapshots, packets, markers);

        // 2. Serialize recording.tmcpr
        ByteArrayOutputStream tmcprBaos = new ByteArrayOutputStream();
        try (DataOutputStream dos = new DataOutputStream(tmcprBaos)) {
            for (McprPacket packet : packets) {
                packet.writeTo(dos);
            }
        }
        byte[] tmcprBytes = tmcprBaos.toByteArray();
        long tmcprCrc32 = CRC32Util.compute(tmcprBytes);

        // 3. Prepare metaData.json
        int durationMs = (int) Math.max(1000, metadata.getDurationMs());
        List<String> playerUuids = new ArrayList<>();
        if (!snapshots.isEmpty()) {
            for (UUID uid : snapshots.get(0).getSnapshot().getParticipants().keySet()) {
                playerUuids.add(uid.toString());
            }
        }

        McprMetadata mcprMeta = new McprMetadata(
                "CGC Match (" + manifest.getGameModeId() + ")",
                durationMs,
                metadata.getStartedAtEpochMs(),
                playerUuids
        );
        String metaJson = GSON.toJson(mcprMeta);
        String markersJson = GSON.toJson(markers);
        String modsJson = "{}";
        String crcString = String.valueOf(tmcprCrc32);

        // 4. Create ZIP (.mcpr)
        if (targetMcprFile.getParent() != null) {
            Files.createDirectories(targetMcprFile.getParent());
        }

        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(targetMcprFile))) {
            addZipEntry(zos, "metaData.json", metaJson.getBytes(StandardCharsets.UTF_8));
            addZipEntry(zos, "recording.tmcpr", tmcprBytes);
            addZipEntry(zos, "recording.tmcpr.crc32", crcString.getBytes(StandardCharsets.UTF_8));
            addZipEntry(zos, "markers.json", markersJson.getBytes(StandardCharsets.UTF_8));
            addZipEntry(zos, "mods.json", modsJson.getBytes(StandardCharsets.UTF_8));
        }

        return targetMcprFile;
    }

    private void buildPacketsAndMarkers(ReplayMetadata metadata,
                                        List<RecordedEvent> recordedEvents,
                                        List<RecordedSnapshot> snapshots,
                                        List<McprPacket> packets,
                                        List<McprMarker> markers) throws IOException {
        markers.add(new McprMarker("Match Start", 0));

        // Add initial player info & spawn packets from first snapshot
        if (!snapshots.isEmpty()) {
            GameStateSnapshot initial = snapshots.get(0).getSnapshot();
            int entityId = 1000;
            for (GameStateSnapshot.ParticipantSnapshot p : initial.getParticipants().values()) {
                packets.add(McprPacketFactory.createPlayerInfoAdd(0, p.getId(), p.getName()));
                Vector3d pos = p.getPosition() != null ? p.getPosition() : Vector3d.ZERO;
                packets.add(McprPacketFactory.createSpawnPlayerEntity(0, entityId++, p.getId(), pos, 0f, 0f));
            }
        }

        // Process recorded events into packets and markers
        for (RecordedEvent re : recordedEvents) {
            int t = (int) re.getTimestampMs();
            String type = re.getEventType();

            if (re.getPayload() != null && re.getPayload().length > 0) {
                String json = new String(re.getPayload(), StandardCharsets.UTF_8);
                if (type.contains("EntityMoveEvent")) {
                    try {
                        EntityMoveEvent move = GSON.fromJson(json, EntityMoveEvent.class);
                        if (move != null && move.getPosition() != null) {
                            packets.add(McprPacketFactory.createEntityPosition(
                                    t, move.getEntityId(), move.getPosition(), move.getYaw(), move.getPitch(), move.isOnGround()
                            ));
                        }
                    } catch (Exception ignored) {}
                } else if (type.contains("BlockChangeEvent")) {
                    try {
                        BlockChangeEvent b = GSON.fromJson(json, BlockChangeEvent.class);
                        if (b != null) {
                            int stateId = "minecraft:air".equalsIgnoreCase(b.getBlockId()) ? 0 : 1;
                            packets.add(McprPacketFactory.createBlockUpdate(t, b.getX(), b.getY(), b.getZ(), stateId));
                        }
                    } catch (Exception ignored) {}
                } else if (type.contains("EntitySpawnEvent")) {
                    try {
                        EntitySpawnEvent s = GSON.fromJson(json, EntitySpawnEvent.class);
                        if (s != null && s.getPosition() != null) {
                            if ("player".equalsIgnoreCase(s.getEntityType())) {
                                packets.add(McprPacketFactory.createPlayerInfoAdd(t, s.getUuid(), s.getName()));
                                packets.add(McprPacketFactory.createSpawnPlayerEntity(t, s.getEntityId(), s.getUuid(), s.getPosition(), s.getYaw(), s.getPitch()));
                            }
                        }
                    } catch (Exception ignored) {}
                } else if (type.contains("EntityDespawnEvent")) {
                    try {
                        EntityDespawnEvent d = GSON.fromJson(json, EntityDespawnEvent.class);
                        if (d != null) {
                            packets.add(McprPacketFactory.createDestroyEntity(t, d.getEntityId()));
                        }
                    } catch (Exception ignored) {}
                } else if (type.contains("EntityAnimationEvent")) {
                    try {
                        EntityAnimationEvent a = GSON.fromJson(json, EntityAnimationEvent.class);
                        if (a != null) {
                            packets.add(McprPacketFactory.createAnimation(t, a.getEntityId(), a.getAnimationId()));
                        }
                    } catch (Exception ignored) {}
                }
            }

            if (type.contains("GamePhaseChangedEvent")) {
                markers.add(new McprMarker("Phase: " + type, t));
            } else if (type.contains("LeaderDied")) {
                markers.add(new McprMarker("Leader Died", t));
            } else if (type.contains("BorderShrink")) {
                markers.add(new McprMarker("Border Collapse", t));
            } else if (type.contains("Victory") || type.contains("MatchEndedEvent")) {
                markers.add(new McprMarker("Match Ended (" + (metadata != null ? metadata.getWinnerId() : "unknown") + ")", t));
            }
        }

        // Sort packets strictly monotonically by timestampMs
        packets.sort(Comparator.comparingInt(McprPacket::getTimestampMs));
    }

    private void addZipEntry(ZipOutputStream zos, String entryName, byte[] data) throws IOException {
        ZipEntry entry = new ZipEntry(entryName);
        zos.putNextEntry(entry);
        zos.write(data);
        zos.closeEntry();
    }

    public static boolean validateMcpr(Path mcprFile) throws IOException {
        Preconditions.checkNotNull(mcprFile, "mcprFile cannot be null");
        if (!Files.exists(mcprFile) || Files.size(mcprFile) == 0) {
            return false;
        }

        try (ZipFile zip = new ZipFile(mcprFile.toFile())) {
            ZipEntry metaEntry = zip.getEntry("metaData.json");
            ZipEntry tmcprEntry = zip.getEntry("recording.tmcpr");
            ZipEntry crcEntry = zip.getEntry("recording.tmcpr.crc32");
            ZipEntry markersEntry = zip.getEntry("markers.json");

            if (metaEntry == null || tmcprEntry == null || crcEntry == null) {
                return false;
            }

            // Verify metaData.json
            try (Reader reader = new InputStreamReader(zip.getInputStream(metaEntry), StandardCharsets.UTF_8)) {
                McprMetadata meta = GSON.fromJson(reader, McprMetadata.class);
                if (meta == null || !"MCPR".equals(meta.getFileFormat()) || meta.getProtocol() <= 0) {
                    return false;
                }
            } catch (Exception e) {
                return false;
            }

            // Verify CRC32 of recording.tmcpr
            byte[] tmcprBytes = zip.getInputStream(tmcprEntry).readAllBytes();
            long actualCrc = CRC32Util.compute(tmcprBytes);

            String expectedCrcStr = new String(zip.getInputStream(crcEntry).readAllBytes(), StandardCharsets.UTF_8).trim();
            long expectedCrc;
            try {
                expectedCrc = Long.parseLong(expectedCrcStr);
            } catch (NumberFormatException e) {
                return false;
            }

            if (actualCrc != expectedCrc) {
                return false; // CRC32 mismatch
            }

            // Verify packet headers in recording.tmcpr
            try (DataInputStream dis = new DataInputStream(new ByteArrayInputStream(tmcprBytes))) {
                int lastTimestamp = -1;
                while (dis.available() > 0) {
                    int timestamp = dis.readInt();
                    int length = dis.readInt();
                    if (timestamp < lastTimestamp) {
                        return false; // non-monotonic timestamp
                    }
                    if (length <= 0 || length > 10_000_000) {
                        return false; // corrupt length
                    }
                    byte[] packet = new byte[length];
                    dis.readFully(packet);
                    lastTimestamp = timestamp;
                }
            } catch (Exception e) {
                return false;
            }
        } catch (java.util.zip.ZipException e) {
            return false;
        }
        return true;
    }
}
