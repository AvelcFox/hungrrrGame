package com.avelc.cgc.modules.replay.serialization;

import java.util.zip.CRC32;

public final class CRC32Util {
    private CRC32Util() {}

    public static long compute(byte[] data) {
        if (data == null || data.length == 0) return 0;
        CRC32 crc = new CRC32();
        crc.update(data);
        return crc.getValue();
    }
}
