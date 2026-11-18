package com.avelc.cgc.replay;

import com.avelc.cgc.core.bootstrap.CGCBootstrap;
import com.avelc.cgc.core.configuration.CoreConfig;
import com.avelc.cgc.core.events.world.BlockChangeEvent;
import com.avelc.cgc.core.events.world.EntityAnimationEvent;
import com.avelc.cgc.core.events.world.EntityDespawnEvent;
import com.avelc.cgc.core.events.world.EntityMoveEvent;
import com.avelc.cgc.core.events.world.EntitySpawnEvent;
import com.avelc.cgc.core.players.GameParticipant;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.core.teams.GameTeam;
import com.avelc.cgc.modules.replay.ReplayModule;
import com.avelc.cgc.modules.replay.export.mcpr.McprExporter;
import com.avelc.cgc.modules.replay.export.mcpr.McprMetadata;
import com.avelc.cgc.modules.replay.export.mcpr.McprPacketFactory;
import com.avelc.cgc.modules.replay.export.mcpr.VarIntUtil;
import com.avelc.cgc.modules.replay.recording.RecordingSession;
import com.avelc.cgc.modules.replay.serialization.CRC32Util;
import com.avelc.cgc.shared.models.GameColor;
import com.avelc.cgc.shared.models.Vector3d;
import com.google.gson.Gson;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("ReplayMod .mcpr (Protocol 767) Deep Protocol Compatibility Audit")
public class McprProtocolCompatibilityTest {

    private static final Gson GSON = new Gson();

    @Test
    @DisplayName("Verify .mcpr Archive Structure, Protocol 767 Packets, Monotonic Timestamps and CRC32")
    public void testDeepMcprProtocolCompliance(@TempDir Path tempDir) throws Exception {
        CoreConfig config = new CoreConfig();
        config.setReplayStoragePath(tempDir.resolve("replays").toString());
        var core = CGCBootstrap.create(config);

        ReplayModule replayModule = new ReplayModule();
        core.getModuleManager().registerModule(replayModule);
        core.getModuleManager().initializeAll();
        core.getModuleManager().activateAll();

        core.registerGameMode(
                new com.avelc.cgc.core.api.GameModeDescriptor("protocol-audit", "Protocol Audit", "", 1, 10),
                () -> new com.avelc.cgc.core.api.GameMode() {
                    @Override public void onSessionCreated(GameSession s) {}
                    @Override public void onPrepare(GameSession s) {}
                    @Override public void onStart(GameSession s) {}
                    @Override public void onTick(GameSession s) {}
                    @Override public void onStop(GameSession s) {}
                }
        );

        GameSession session = core.createSession("audit-session-1", "protocol-audit", null);

        UUID aliceUuid = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UUID bobUuid = UUID.fromString("22222222-2222-2222-2222-222222222222");

        GameParticipant alice = new GameParticipant(aliceUuid, "Alice_Warrior");
        GameParticipant bob = new GameParticipant(bobUuid, "Bob_Sniper");
        alice.setPosition(new Vector3d(100.5, 65.0, -200.5));
        bob.setPosition(new Vector3d(105.0, 65.0, -195.0));

        session.getPlayerManager().registerParticipant(alice);
        session.getPlayerManager().registerParticipant(bob);

        GameTeam team = new GameTeam("red", "Red Team", GameColor.RED);
        team.addMember(aliceUuid);
        session.getTeamManager().registerTeam(team);

        RecordingSession recording = replayModule.startRecording(session);
        session.start();

        // 1. Dispatch distinct world events with timestamp progression
        session.getEventBus().dispatch(new EntitySpawnEvent(session.getId(), 201, aliceUuid, "Alice_Warrior", "player",
                new Vector3d(100.5, 65.0, -200.5), 90.0f, 15.0f));

        session.getEventBus().dispatch(new EntityMoveEvent(session.getId(), 201,
                new Vector3d(102.0, 65.0, -198.5), 95.0f, 10.0f, 95.0f, true, false, true));

        session.getEventBus().dispatch(new EntityAnimationEvent(session.getId(), 201, EntityAnimationEvent.SWING_MAIN_HAND));

        session.getEventBus().dispatch(new BlockChangeEvent(session.getId(), 102, 64, -198, "minecraft:stone", "minecraft:air"));

        session.getEventBus().dispatch(new EntityAnimationEvent(session.getId(), 201, EntityAnimationEvent.CRITICAL_HIT));

        session.getEventBus().dispatch(new EntityDespawnEvent(session.getId(), 201));

        recording.takeSnapshot();
        session.end(team.getId(), "Victory");
        recording.finish();

        Path mcprExport = tempDir.resolve("audit_protocol.mcpr");
        replayModule.exportToMcpr("audit-session-1", mcprExport);

        assertTrue(Files.exists(mcprExport), "Exported .mcpr must exist on disk");
        assertTrue(Files.size(mcprExport) > 0, "Exported .mcpr must not be empty");

        // 2. Validate ZIP container and all mandatory ReplayMod files
        try (ZipFile zip = new ZipFile(mcprExport.toFile())) {
            assertNotNull(zip.getEntry("metaData.json"), "metaData.json must be present");
            assertNotNull(zip.getEntry("recording.tmcpr"), "recording.tmcpr must be present");
            assertNotNull(zip.getEntry("recording.tmcpr.crc32"), "recording.tmcpr.crc32 must be present");
            assertNotNull(zip.getEntry("markers.json"), "markers.json must be present");
            assertNotNull(zip.getEntry("mods.json"), "mods.json must be present");

            // 3. Inspect metaData.json schema
            byte[] metaBytes = zip.getInputStream(zip.getEntry("metaData.json")).readAllBytes();
            McprMetadata meta = GSON.fromJson(new String(metaBytes, StandardCharsets.UTF_8), McprMetadata.class);
            assertNotNull(meta);
            assertEquals("MCPR", meta.getFileFormat(), "File format must be 'MCPR'");
            assertEquals(14, meta.getFileFormatVersion(), "Format version must be 14 (ReplayMod modern standard)");
            assertEquals(767, meta.getProtocol(), "Protocol must be 767 (Minecraft 1.21.1)");
            assertEquals("1.21.1", meta.getMcversion(), "mcversion must be 1.21.1");
            assertTrue(meta.getDuration() >= 0, "Duration must be non-negative");
            assertTrue(meta.getPlayers().contains(aliceUuid.toString()));
            assertTrue(meta.getPlayers().contains(bobUuid.toString()));

            // 4. Validate CRC32 file matches exact recording.tmcpr byte stream
            byte[] tmcprBytes = zip.getInputStream(zip.getEntry("recording.tmcpr")).readAllBytes();
            long actualCrc = CRC32Util.compute(tmcprBytes);
            String crcText = new String(zip.getInputStream(zip.getEntry("recording.tmcpr.crc32")).readAllBytes(), StandardCharsets.UTF_8).trim();
            long expectedCrc = Long.parseLong(crcText);
            assertEquals(expectedCrc, actualCrc, "recording.tmcpr CRC32 checksum in crc file must strictly match calculated CRC32");

            // 5. Deep packet protocol parsing (VarInt, packet IDs, payload structures)
            Set<Integer> encounteredPacketIds = new HashSet<>();
            int packetCount = 0;
            int previousTimestamp = -1;

            try (DataInputStream dis = new DataInputStream(new ByteArrayInputStream(tmcprBytes))) {
                while (dis.available() > 0) {
                    int timestampMs = dis.readInt();
                    int length = dis.readInt();

                    assertTrue(timestampMs >= previousTimestamp,
                            "Timestamps in recording.tmcpr must be strictly non-decreasing (monotonic). Found " + timestampMs + " < " + previousTimestamp);
                    assertTrue(length > 0 && length <= 2_000_000,
                            "Packet length must be valid (positive and bounded). Found: " + length);

                    byte[] packetData = new byte[length];
                    dis.readFully(packetData);

                    // Decode packet ID using VarInt specification
                    ByteArrayInputStream pIn = new ByteArrayInputStream(packetData);
                    int packetId = VarIntUtil.readVarInt(pIn);
                    encounteredPacketIds.add(packetId);
                    packetCount++;

                    // Verify packet semantics for protocol 767
                    switch (packetId) {
                        case McprPacketFactory.PACKET_PLAYER_INFO_UPDATE -> {
                            // Player info update (0x3E)
                            int action = pIn.read();
                            assertTrue(action > 0, "Action mask must be valid");
                            int numPlayers = VarIntUtil.readVarInt(pIn);
                            assertEquals(1, numPlayers, "Should update 1 player per packet");
                        }
                        case McprPacketFactory.PACKET_SPAWN_ENTITY -> {
                            // Spawn Entity (0x01)
                            int entityId = VarIntUtil.readVarInt(pIn);
                            assertTrue(entityId > 0, "Entity ID must be positive");
                            DataInputStream pDis = new DataInputStream(pIn);
                            long msb = pDis.readLong();
                            long lsb = pDis.readLong();
                            assertNotNull(new UUID(msb, lsb));
                            int entityType = VarIntUtil.readVarInt(pIn);
                            assertEquals(McprPacketFactory.ENTITY_TYPE_PLAYER, entityType);
                            double x = pDis.readDouble();
                            double y = pDis.readDouble();
                            double z = pDis.readDouble();
                            assertFalse(Double.isNaN(x) || Double.isNaN(y) || Double.isNaN(z));
                        }
                        case McprPacketFactory.PACKET_ENTITY_POSITION -> {
                            // Entity Position (0x1D)
                            int entityId = VarIntUtil.readVarInt(pIn);
                            assertTrue(entityId > 0);
                            DataInputStream pDis = new DataInputStream(pIn);
                            double x = pDis.readDouble();
                            double y = pDis.readDouble();
                            double z = pDis.readDouble();
                            assertFalse(Double.isNaN(x) || Double.isNaN(y) || Double.isNaN(z));
                        }
                        case McprPacketFactory.PACKET_BLOCK_UPDATE -> {
                            // Block Update (0x09)
                            DataInputStream pDis = new DataInputStream(pIn);
                            long packedPos = pDis.readLong();
                            int blockStateId = VarIntUtil.readVarInt(pIn);
                            assertTrue(blockStateId >= 0);
                        }
                        case McprPacketFactory.PACKET_REMOVE_ENTITIES -> {
                            // Remove Entities (0x40)
                            int count = VarIntUtil.readVarInt(pIn);
                            assertTrue(count >= 1);
                            int removedId = VarIntUtil.readVarInt(pIn);
                            assertTrue(removedId > 0);
                        }
                        case McprPacketFactory.PACKET_ANIMATION -> {
                            // Animation (0x03)
                            int entityId = VarIntUtil.readVarInt(pIn);
                            int anim = pIn.read();
                            assertTrue(anim >= 0 && anim <= 5);
                        }
                        default -> {
                            // Valid protocol packet
                            assertTrue(packetId >= 0 && packetId <= 0x80, "Unknown packet ID: " + packetId);
                        }
                    }

                    previousTimestamp = timestampMs;
                }
            }

            assertTrue(packetCount >= 5, "Audit recording must contain multiple decoded packets (found: " + packetCount + ")");
            assertTrue(encounteredPacketIds.contains(McprPacketFactory.PACKET_PLAYER_INFO_UPDATE));
            assertTrue(encounteredPacketIds.contains(McprPacketFactory.PACKET_SPAWN_ENTITY));
            assertTrue(encounteredPacketIds.contains(McprPacketFactory.PACKET_ENTITY_POSITION));
            assertTrue(encounteredPacketIds.contains(McprPacketFactory.PACKET_BLOCK_UPDATE));
            assertTrue(encounteredPacketIds.contains(McprPacketFactory.PACKET_ANIMATION));
            assertTrue(encounteredPacketIds.contains(McprPacketFactory.PACKET_REMOVE_ENTITIES));

            // 6. Inspect markers.json
            byte[] markersBytes = zip.getInputStream(zip.getEntry("markers.json")).readAllBytes();
            String markersJson = new String(markersBytes, StandardCharsets.UTF_8);
            assertTrue(markersJson.contains("Match Start"));
            assertTrue(markersJson.contains("Match Ended"));
        }

        core.shutdown();
    }
}
