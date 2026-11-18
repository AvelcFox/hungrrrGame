package com.avelc.cgc.core.players;

import java.io.Serializable;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class PlayerStats implements Serializable {
    private static final long serialVersionUID = 1L;

    private final AtomicInteger kills = new AtomicInteger(0);
    private final AtomicInteger deaths = new AtomicInteger(0);
    private final AtomicInteger score = new AtomicInteger(0);
    private volatile int placement = 0;
    private final Map<String, Double> customMetrics = new ConcurrentHashMap<>();

    public int getKills() {
        return kills.get();
    }

    public int incrementKills() {
        return kills.incrementAndGet();
    }

    public int getDeaths() {
        return deaths.get();
    }

    public int incrementDeaths() {
        return deaths.incrementAndGet();
    }

    public int getScore() {
        return score.get();
    }

    public void addScore(int delta) {
        score.addAndGet(delta);
    }

    public int getPlacement() {
        return placement;
    }

    public void setPlacement(int placement) {
        this.placement = placement;
    }

    public void setMetric(String key, double value) {
        customMetrics.put(key, value);
    }

    public double getMetric(String key) {
        return customMetrics.getOrDefault(key, 0.0);
    }

    public Map<String, Double> getAllMetrics() {
        return new ConcurrentHashMap<>(customMetrics);
    }

    public void reset() {
        kills.set(0);
        deaths.set(0);
        score.set(0);
        placement = 0;
        customMetrics.clear();
    }
}
