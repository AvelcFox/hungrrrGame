package com.avelc.cgc.modules.replay.serialization;

import com.avelc.cgc.core.state.GameStateSnapshot;
import com.avelc.cgc.modules.replay.model.RecordedEvent;
import com.avelc.cgc.modules.replay.model.RecordedSnapshot;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

public class BinaryReplaySerializer implements ReplaySerializer {
    public static final int EVENT_MAGIC = 0x45564E54;    // 'EVNT'
    public static final int SNAPSHOT_MAGIC = 0x534E4150; // 'SNAP'

    @Override
    public byte[] serializeEvents(List<RecordedEvent> events) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (DataOutputStream dos = new DataOutputStream(baos)) {
            dos.writeInt(EVENT_MAGIC);
            dos.writeInt(events != null ? events.size() : 0);

            if (events != null) {
                for (RecordedEvent event : events) {
                    ByteArrayOutputStream recordBaos = new ByteArrayOutputStream();
                    try (DataOutputStream recordDos = new DataOutputStream(recordBaos)) {
                        recordDos.writeLong(event.getTimestampMs());
                        recordDos.writeLong(event.getSequenceNumber());
                        recordDos.writeUTF(event.getEventId() != null ? event.getEventId() : "");
                        recordDos.writeUTF(event.getSessionId() != null ? event.getSessionId() : "");
                        recordDos.writeUTF(event.getEventType() != null ? event.getEventType() : "");
                        byte[] payload = event.getPayload();
                        recordDos.writeInt(payload != null ? payload.length : 0);
                        if (payload != null && payload.length > 0) {
                            recordDos.write(payload);
                        }
                    }

                    byte[] recordBytes = recordBaos.toByteArray();
                    long crc = CRC32Util.compute(recordBytes);

                    dos.writeInt(recordBytes.length);
                    dos.write(recordBytes);
                    dos.writeLong(crc);
                }
            }
        }
        return baos.toByteArray();
    }

    @Override
    public List<RecordedEvent> deserializeEvents(byte[] data) throws IOException {
        List<RecordedEvent> result = new ArrayList<>();
        if (data == null || data.length == 0) return result;

        try (DataInputStream dis = new DataInputStream(new ByteArrayInputStream(data))) {
            int magic = dis.readInt();
            if (magic != EVENT_MAGIC) {
                throw new IOException("Corrupted events data: Invalid magic number 0x" + Integer.toHexString(magic));
            }

            int count = dis.readInt();
            for (int i = 0; i < count; i++) {
                int length = dis.readInt();
                byte[] recordBytes = new byte[length];
                dis.readFully(recordBytes);
                long expectedCrc = dis.readLong();

                long actualCrc = CRC32Util.compute(recordBytes);
                if (actualCrc != expectedCrc) {
                    throw new IOException(String.format("CRC32 mismatch on event record %d: expected 0x%X, got 0x%X",
                            i, expectedCrc, actualCrc));
                }

                try (DataInputStream recordDis = new DataInputStream(new ByteArrayInputStream(recordBytes))) {
                    long timestampMs = recordDis.readLong();
                    long sequenceNumber = recordDis.readLong();
                    String eventId = recordDis.readUTF();
                    String sessionId = recordDis.readUTF();
                    String eventType = recordDis.readUTF();
                    int payloadLen = recordDis.readInt();
                    byte[] payload = new byte[payloadLen];
                    if (payloadLen > 0) {
                        recordDis.readFully(payload);
                    }
                    result.add(new RecordedEvent(eventId, sessionId, timestampMs, sequenceNumber, eventType, payload));
                }
            }
        }
        return result;
    }

    @Override
    public byte[] serializeSnapshots(List<RecordedSnapshot> snapshots) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (DataOutputStream dos = new DataOutputStream(baos)) {
            dos.writeInt(SNAPSHOT_MAGIC);
            dos.writeInt(snapshots != null ? snapshots.size() : 0);

            if (snapshots != null) {
                for (RecordedSnapshot snapshot : snapshots) {
                    ByteArrayOutputStream recordBaos = new ByteArrayOutputStream();
                    try (DataOutputStream recordDos = new DataOutputStream(recordBaos)) {
                        recordDos.writeLong(snapshot.getTimestampMs());
                        recordDos.writeLong(snapshot.getSequenceNumber());
                        recordDos.writeUTF(snapshot.getSessionId() != null ? snapshot.getSessionId() : "");

                        ByteArrayOutputStream objBaos = new ByteArrayOutputStream();
                        try (ObjectOutputStream oos = new ObjectOutputStream(objBaos)) {
                            oos.writeObject(snapshot.getSnapshot());
                        }
                        byte[] objBytes = objBaos.toByteArray();
                        recordDos.writeInt(objBytes.length);
                        recordDos.write(objBytes);
                    }

                    byte[] recordBytes = recordBaos.toByteArray();
                    long crc = CRC32Util.compute(recordBytes);

                    dos.writeInt(recordBytes.length);
                    dos.write(recordBytes);
                    dos.writeLong(crc);
                }
            }
        }
        return baos.toByteArray();
    }

    @Override
    public List<RecordedSnapshot> deserializeSnapshots(byte[] data) throws IOException {
        List<RecordedSnapshot> result = new ArrayList<>();
        if (data == null || data.length == 0) return result;

        try (DataInputStream dis = new DataInputStream(new ByteArrayInputStream(data))) {
            int magic = dis.readInt();
            if (magic != SNAPSHOT_MAGIC) {
                throw new IOException("Corrupted snapshots data: Invalid magic number 0x" + Integer.toHexString(magic));
            }

            int count = dis.readInt();
            for (int i = 0; i < count; i++) {
                int length = dis.readInt();
                byte[] recordBytes = new byte[length];
                dis.readFully(recordBytes);
                long expectedCrc = dis.readLong();

                long actualCrc = CRC32Util.compute(recordBytes);
                if (actualCrc != expectedCrc) {
                    throw new IOException(String.format("CRC32 mismatch on snapshot record %d: expected 0x%X, got 0x%X",
                            i, expectedCrc, actualCrc));
                }

                try (DataInputStream recordDis = new DataInputStream(new ByteArrayInputStream(recordBytes))) {
                    long timestampMs = recordDis.readLong();
                    long sequenceNumber = recordDis.readLong();
                    String sessionId = recordDis.readUTF();
                    int objLen = recordDis.readInt();
                    byte[] objBytes = new byte[objLen];
                    recordDis.readFully(objBytes);

                    try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(objBytes))) {
                        GameStateSnapshot gss = (GameStateSnapshot) ois.readObject();
                        result.add(new RecordedSnapshot(sessionId, timestampMs, sequenceNumber, gss));
                    } catch (ClassNotFoundException e) {
                        throw new IOException("Failed to deserialize GameStateSnapshot: " + e.getMessage(), e);
                    }
                }
            }
        }
        return result;
    }
}
