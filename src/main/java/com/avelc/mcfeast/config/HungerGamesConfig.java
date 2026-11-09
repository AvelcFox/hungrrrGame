package com.avelc.mcfeast.config;

import com.avelc.mcfeast.core.arena.SpawnPoint;

import java.util.*;

public class HungerGamesConfig {
    // Multi-World Architecture: Default Overworld is the Lobby, Arena is the Game World
    public String lobbyDimension = "minecraft:overworld";
    public SpawnPoint lobbySpawn = new SpawnPoint(0.0, 100.0, 0.0, 0.0f, 0.0f, "minecraft:overworld");
    public String gameDimension = "minecraft:overworld"; // can be custom dimension, e.g. "mcfeast:arena"
    public String gameNetherDimension = "minecraft:the_nether";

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

    // Replay options: "ARENA_CHUNKS" (1 unified arena file), "MASTER_CAMERA" (1 spectator bot file), "ALL_PLAYERS" (32 POV files), "HYBRID"
    public String replayMode = "ARENA_CHUNKS";
    public String replayMasterName = "Feast_Match";
    public String cameraBotName = "FeastCamera";
    public int cameraBotY = 150;
    public boolean autoConfigureServerReplay = true;

    public Map<String, TeamConfig> teams = new LinkedHashMap<>();

    public static class TeamConfig {
        public String displayName;
        public String color;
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

        List<SpawnPoint> redSpawns = List.of(
                new SpawnPoint(100, 100, 0),
                new SpawnPoint(105, 100, 0),
                new SpawnPoint(110, 100, 0),
                new SpawnPoint(115, 100, 0)
        );
        config.teams.put("red", new TeamConfig("Вишневые лисички", "RED", new ArrayList<>(redSpawns)));

        List<SpawnPoint> blueSpawns = List.of(
                new SpawnPoint(-100, 100, 0),
                new SpawnPoint(-105, 100, 0),
                new SpawnPoint(-110, 100, 0),
                new SpawnPoint(-115, 100, 0)
        );
        config.teams.put("blue", new TeamConfig("Ледяные драконы", "AQUA", new ArrayList<>(blueSpawns)));

        List<SpawnPoint> greenSpawns = List.of(
                new SpawnPoint(0, 100, 100),
                new SpawnPoint(0, 100, 105),
                new SpawnPoint(0, 100, 110),
                new SpawnPoint(0, 100, 115)
        );
        config.teams.put("green", new TeamConfig("Лесные стражи", "DARK_GREEN", new ArrayList<>(greenSpawns)));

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
