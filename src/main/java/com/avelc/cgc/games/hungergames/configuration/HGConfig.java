package com.avelc.cgc.games.hungergames.configuration;

import com.avelc.cgc.core.configuration.ConfigNode;

public class HGConfig {
    private final ConfigNode node;

    public HGConfig() {
        this(new ConfigNode());
    }

    public HGConfig(ConfigNode node) {
        this.node = node != null ? node : new ConfigNode();
    }

    public ConfigNode getNode() {
        return node;
    }

    public boolean isDebugMode() {
        return node.getBoolean("debug", false);
    }

    public void setDebugMode(boolean debug) {
        node.set("debug", debug);
    }

    public int getCountdownSeconds() {
        return isDebugMode() ? 3 : node.getInt("countdown_seconds", 15);
    }

    public int getGraceSeconds() {
        return isDebugMode() ? 10 : node.getInt("grace_seconds", 300);
    }

    public int getPvPSeconds() {
        return isDebugMode() ? 10 : node.getInt("pvp_seconds", 600);
    }

    public int getNetherOpenSeconds() {
        return isDebugMode() ? 10 : node.getInt("nether_open_seconds", 1200);
    }

    public int getPreSuddenDeathSeconds() {
        return isDebugMode() ? 10 : node.getInt("pre_sudden_death_seconds", 600);
    }

    public int getRespawnDelaySeconds() {
        return node.getInt("respawn_delay_seconds", 5);
    }

    public double getCenterX() {
        return node.getDouble("center_x", 0.0);
    }

    public double getCenterZ() {
        return node.getDouble("center_z", 0.0);
    }

    public double getStartBorderSize() {
        return node.getDouble("start_border_size", 5000.0);
    }

    public double getEndBorderSize() {
        return node.getDouble("end_border_size", 50.0);
    }

    public int getShrinkDurationSeconds() {
        return isDebugMode() ? 10 : node.getInt("shrink_duration_seconds", 900);
    }
}
