package com.avelc.cgc.modules.replay.export.mcpr;

import java.io.Serializable;

public class McprMarker implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String value;
    private final int time;

    public McprMarker(String value, int time) {
        this.value = value != null ? value : "";
        this.time = Math.max(0, time);
    }

    public String getValue() {
        return value;
    }

    public int getTime() {
        return time;
    }
}
