package com.avelc.cgc.modules.replay.voice;

import com.avelc.cgc.modules.replay.serialization.CRC32Util;

import java.io.*;

public class VoiceFrame implements Serializable, Comparable<VoiceFrame> {
    private static final long serialVersionUID = 1L;

    public static final int DEFAULT_DURATION_MS = 20;

    private final long timestampMs; // relative to match start
    private final long sequenceNumber;
    private final boolean whispering;
    private final byte[] opusData;
    private final int durationMs;

    public VoiceFrame(long timestampMs, long sequenceNumber, boolean whispering, byte[] opusData) {
        this(timestampMs, sequenceNumber, whispering, opusData, DEFAULT_DURATION_MS);
    }

    public VoiceFrame(long timestampMs, long sequenceNumber, boolean whispering, byte[] opusData, int durationMs) {
        this.timestampMs = Math.max(0, timestampMs);
        this.sequenceNumber = sequenceNumber;
        this.whispering = whispering;
        this.opusData = opusData != null ? opusData : new byte[0];
        this.durationMs = durationMs > 0 ? durationMs : DEFAULT_DURATION_MS;
    }

    public long getTimestampMs() {
        return timestampMs;
    }

    public long getSequenceNumber() {
        return sequenceNumber;
    }

    public boolean isWhispering() {
        return whispering;
    }

    public byte[] getOpusData() {
        return opusData;
    }

    public int getDurationMs() {
        return durationMs;
    }

    public void writeTo(DataOutputStream dos) throws IOException {
        dos.writeLong(timestampMs);
        dos.writeLong(sequenceNumber);
        dos.writeBoolean(whispering);
        dos.writeInt(durationMs);
        dos.writeInt(opusData.length);
        if (opusData.length > 0) {
            dos.write(opusData);
        }
        long crc = CRC32Util.compute(opusData);
        dos.writeLong(crc);
    }

    public static VoiceFrame readFrom(DataInputStream dis) throws IOException {
        long timestampMs = dis.readLong();
        long seq = dis.readLong();
        boolean whispering = dis.readBoolean();
        int durationMs = dis.readInt();
        int len = dis.readInt();
        if (len < 0 || len > 1_000_000) {
            throw new IOException("Invalid Opus frame length: " + len);
        }
        byte[] opusData = new byte[len];
        if (len > 0) {
            dis.readFully(opusData);
        }
        long expectedCrc = dis.readLong();
        long actualCrc = CRC32Util.compute(opusData);
        if (expectedCrc != actualCrc) {
            throw new IOException(String.format("Voice frame CRC mismatch: expected 0x%X, got 0x%X", expectedCrc, actualCrc));
        }
        return new VoiceFrame(timestampMs, seq, whispering, opusData, durationMs);
    }

    @Override
    public int compareTo(VoiceFrame o) {
        int cmp = Long.compare(this.timestampMs, o.timestampMs);
        if (cmp != 0) return cmp;
        return Long.compare(this.sequenceNumber, o.sequenceNumber);
    }
}
