package com.avelc.cgc.core.events.world;

import com.avelc.cgc.core.events.GameEvent;
import com.avelc.cgc.shared.models.Vector3d;

public class BlockChangeEvent extends GameEvent {
    private final int x;
    private final int y;
    private final int z;
    private final String blockId;
    private final String oldBlockId;

    public BlockChangeEvent(String sessionId, int x, int y, int z, String blockId, String oldBlockId) {
        super(sessionId);
        this.x = x;
        this.y = y;
        this.z = z;
        this.blockId = blockId;
        this.oldBlockId = oldBlockId;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getZ() {
        return z;
    }

    public String getBlockId() {
        return blockId;
    }

    public String getOldBlockId() {
        return oldBlockId;
    }
}
