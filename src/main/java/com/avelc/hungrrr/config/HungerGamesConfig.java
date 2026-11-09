package com.avelc.hungrrr.config;

import com.avelc.hungrrr.core.arena.SpawnPoint;

import java.util.*;

public class HungerGamesConfig {
    public double centerX = 0.0;
    public double centerZ = 0.0;
    public double startSize = 5000.0;
    public double adOpenSize = 5000.0;
    public double endSize = 50.0;
    public int shrinkTimeSeconds = 900;

    public int pvpTimeSeconds = 300;         // 5 minutes
    public int netherOpenTimeSeconds = 900;   // 15 minutes
    public int netherCloseTimeSeconds = 1200; // 20 minutes
    public int suddenDeathTimeSeconds = 600;  // 10 minutes

    public boolean debugMode = false;
    public int debugPhaseSeconds = 10;
    public int respawnDelaySeconds = 5;

    public boolean serverReplayModuleEnabled = true;
    public boolean polymerModuleEnabled = false;

    public Map<String, TeamConfig> teams = new LinkedHashMap<>();

    public static class TeamConfig {
        public String displayName;
        public String color; // e.g. "RED", "AQUA", "DARK_GREEN", "YELLOW"
        public List<SpawnPoint> spawns = new ArrayList<>();

        public TeamConfig() {}

        public TeamConfig(String displayName, String color, List<SpawnPoint> spawns) {
            this.displayName = displayName;
            this.color = color;
            this.spawns = spawns;
        }
    }

    public static HungerGamesConfig createDefault() {
        HungerGamesConfig config = new HungerGamesConfig();

        // Red
        List<SpawnPoint> redSpawns = List.of(
                new SpawnPoint(100, 100, 0),
                new SpawnPoint(105, 100, 0),
                new SpawnPoint(110, 100, 0),
                new SpawnPoint(115, 100, 0)
        );
        config.teams.put("red", new TeamConfig("Вишневые лисички", "RED", new ArrayList<>(redSpawns)));

        // Blue
        List<SpawnPoint> blueSpawns = List.of(
                new SpawnPoint(-100, 100, 0),
                new SpawnPoint(-105, 100, 0),
                new SpawnPoint(-110, 100, 0),
                new SpawnPoint(-115, 100, 0)
        );
        config.teams.put("blue", new TeamConfig("Ледяные драконы", "AQUA", new ArrayList<>(blueSpawns)));

        // Green
        List<SpawnPoint> greenSpawns = List.of(
                new SpawnPoint(0, 100, 100),
                new SpawnPoint(0, 100, 105),
                new SpawnPoint(0, 100, 110),
                new SpawnPoint(0, 100, 115)
        );
        config.teams.put("green", new TeamConfig("Лесные стражи", "DARK_GREEN", new ArrayList<>(greenSpawns)));

        // Yellow
        List<SpawnPoint> yellowSpawns = List.of(
                new SpawnPoint(0, 100, -100),
                new SpawnPoint(0, 100, -105),
                new SpawnPoint(0, 100, -110),
                new SpawnPoint(0, 100, -115)
        );
        config.teams.put("yellow", new TeamConfig("Пушистые печеньки", "YELLOW", new ArrayList<>(yellowSpawns)));

        return config;
    }
}
