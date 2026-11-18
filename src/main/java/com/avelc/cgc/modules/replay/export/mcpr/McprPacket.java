package com.avelc.cgc.modules.replay.export.mcpr;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.Serializable;

public class McprPacket implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int timestampMs;
    private final byte[] packetData;

    public McprPacket(int timestampMs, byte[] packetData) {
        this.timestampMs = Math.max(0, timestampMs);
        this.packetData = packetData != null ? packetData : new byte[0];
    }

    public int getTimestampMs() {
        return timestampMs;
    }

    public byte[] getPacketData() {
        return packetData;
    }

    public void writeTo(OutputStream out) throws IOException {
        DataOutputStream dos = (out instanceof DataOutputStream d) ? d : new DataOutputStream(out);
        dos.writeInt(timestampMs);
        dos.writeInt(packetData.length);
        dos.write(packetData);
    }
}
