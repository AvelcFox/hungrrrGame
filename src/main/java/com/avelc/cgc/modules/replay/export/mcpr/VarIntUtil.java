package com.avelc.cgc.modules.replay.export.mcpr;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;

public final class VarIntUtil {
    private VarIntUtil() {}

    public static void writeVarInt(OutputStream out, int value) throws IOException {
        while ((value & 0xFFFFFF80) != 0L) {
            out.write((value & 0x7F) | 0x80);
            value >>>= 7;
        }
        out.write(value & 0x7F);
    }

    public static byte[] encodeVarInt(int value) {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try {
            writeVarInt(baos, value);
        } catch (IOException ignored) {}
        return baos.toByteArray();
    }

    public static int readVarInt(java.io.InputStream in) throws IOException {
        int value = 0;
        int position = 0;
        byte currentByte;

        while (true) {
            int b = in.read();
            if (b == -1) {
                throw new java.io.EOFException("Unexpected end of stream while reading VarInt");
            }
            currentByte = (byte) b;
            value |= (currentByte & 0x7F) << position;

            if ((currentByte & 0x80) == 0) break;

            position += 7;
            if (position >= 32) {
                throw new RuntimeException("VarInt is too big");
            }
        }

        return value;
    }
}
