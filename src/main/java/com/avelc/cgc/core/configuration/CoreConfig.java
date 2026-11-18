package com.avelc.cgc.core.configuration;

import java.util.ArrayList;
import java.util.List;

public class CoreConfig {
    private final ConfigNode node;

    public CoreConfig() {
        this(new ConfigNode());
    }

    public CoreConfig(ConfigNode node) {
        this.node = node != null ? node : new ConfigNode();
    }

    public ConfigNode getNode() {
        return node;
    }

    public boolean isReplayEnabled() {
        return node.getBoolean("replay.enabled", true);
    }

    public void setReplayEnabled(boolean enabled) {
        node.set("replay.enabled", enabled);
    }

    public String getReplayStoragePath() {
        return node.getString("replay.storage_path", "replays");
    }

    public void setReplayStoragePath(String path) {
        node.set("replay.storage_path", path);
    }

    public int getSnapshotIntervalTicks() {
        return node.getInt("replay.snapshot_interval_ticks", 100); // every 5 seconds at 20 tps
    }

    public void setSnapshotIntervalTicks(int ticks) {
        node.set("replay.snapshot_interval_ticks", ticks);
    }

    public int getMaxConcurrentSessions() {
        return node.getInt("sessions.max_concurrent", 16);
    }

    public void setMaxConcurrentSessions(int max) {
        node.set("sessions.max_concurrent", max);
    }

    public boolean isVoiceRecordingEnabled() {
        return node.getBoolean("replay.voice.enabled", true);
    }

    public void setVoiceRecordingEnabled(boolean enabled) {
        node.set("replay.voice.enabled", enabled);
    }

    public boolean isVoiceNotifyPlayers() {
        return node.getBoolean("replay.voice.notify_players", true);
    }

    public void setVoiceNotifyPlayers(boolean notify) {
        node.set("replay.voice.notify_players", notify);
    }

    public int getVoiceRetentionDays() {
        return node.getInt("replay.voice.retention_days", 30);
    }

    public void setVoiceRetentionDays(int days) {
        node.set("replay.voice.retention_days", days);
    }

    public ValidationResult validate() {
        List<String> errors = new java.util.ArrayList<>();
        if (getSnapshotIntervalTicks() <= 0) {
            errors.add("replay.snapshot_interval_ticks must be > 0");
        }
        if (getMaxConcurrentSessions() <= 0) {
            errors.add("sessions.max_concurrent must be > 0");
        }
        return errors.isEmpty() ? ValidationResult.valid() : ValidationResult.ofErrors(errors);
    }
}
