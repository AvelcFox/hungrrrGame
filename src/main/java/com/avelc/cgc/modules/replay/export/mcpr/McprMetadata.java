package com.avelc.cgc.modules.replay.export.mcpr;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class McprMetadata implements Serializable {
    private static final long serialVersionUID = 1L;

    public static final String FORMAT_NAME = "MCPR";
    public static final int FORMAT_VERSION = 14;
    public static final int PROTOCOL_1_21_1 = 767;
    public static final String MC_VERSION_1_21_1 = "1.21.1";

    private final boolean singleplayer;
    private final String serverName;
    private final int duration;
    private final long date;
    private final String mcversion;
    private final String fileFormat;
    private final int fileFormatVersion;
    private final int protocol;
    private final String generator;
    private final int selfId;
    private final List<String> players;

    public McprMetadata(String serverName, int duration, long date, List<String> players) {
        this.singleplayer = false;
        this.serverName = serverName != null ? serverName : "CGC Match Server";
        this.duration = Math.max(0, duration);
        this.date = date > 0 ? date : System.currentTimeMillis();
        this.mcversion = MC_VERSION_1_21_1;
        this.fileFormat = FORMAT_NAME;
        this.fileFormatVersion = FORMAT_VERSION;
        this.protocol = PROTOCOL_1_21_1;
        this.generator = "CGC Replay Exporter v1.0.0";
        this.selfId = -1;
        this.players = players != null ? new ArrayList<>(players) : Collections.emptyList();
    }

    public boolean isSingleplayer() {
        return singleplayer;
    }

    public String getServerName() {
        return serverName;
    }

    public int getDuration() {
        return duration;
    }

    public long getDate() {
        return date;
    }

    public String getMcversion() {
        return mcversion;
    }

    public String getFileFormat() {
        return fileFormat;
    }

    public int getFileFormatVersion() {
        return fileFormatVersion;
    }

    public int getProtocol() {
        return protocol;
    }

    public String getGenerator() {
        return generator;
    }

    public int getSelfId() {
        return selfId;
    }

    public List<String> getPlayers() {
        return Collections.unmodifiableList(players);
    }
}
