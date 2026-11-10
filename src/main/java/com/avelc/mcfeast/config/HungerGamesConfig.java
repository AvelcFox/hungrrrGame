package com.avelc.mcfeast.config;

import com.avelc.mcfeast.core.arena.SpawnPoint;

import java.util.*;

public class HungerGamesConfig {
    // Dedicated Dimensions: mcfeast:lobby is the permanent base, minecraft:overworld is the game arena
    public String lobbyDimension = "mcfeast:lobby";
    public SpawnPoint lobbySpawn = new SpawnPoint(0.5, 65.0, 0.5, 0.0f, 0.0f, "mcfeast:lobby");
    public String gameDimension = "minecraft:overworld";
    public String gameNetherDimension = "minecraft:the_nether";

    public double centerX = 0.0;
    public double centerZ = 0.0;
    public double startSize = 5000.0;
    public double adOpenSize = 5000.0;
    public double endSize = 50.0;
    public int shrinkTimeSeconds = 900;

    public int graceTimeSeconds = 300;           // 5 minutes peaceful development
    public int pvpBeforeNetherSeconds = 600;     // 10 minutes pvp before nether opens
    public int netherOpenDurationSeconds = 1200; // 20 minutes nether is open
    public int preSuddenDeathSeconds = 600;      // 10 minutes after nether close before sudden death

    public boolean debugMode = false;
    public int debugPhaseSeconds = 10;
    public int respawnDelaySeconds = 5;

    public boolean serverReplayModuleEnabled = true;
    public boolean polymerModuleEnabled = false;

    // Spectator settings: FIRST_PERSON (locks to alive players, no noclip through blocks), GHOST_ADVENTURE (solid block flight), VANILLA
    public String spectatorMode = "FIRST_PERSON";
    public boolean spectatorLockFirstPerson = true;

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
                new SpawnPoint(100, 100, 0, 0f, 0f, "minecraft:overworld"),
                new SpawnPoint(105, 100, 0, 0f, 0f, "minecraft:overworld"),
                new SpawnPoint(110, 100, 0, 0f, 0f, "minecraft:overworld"),
                new SpawnPoint(115, 100, 0, 0f, 0f, "minecraft:overworld")
        );
        config.teams.put("red", new TeamConfig("Вишневые лисички", "RED", new ArrayList<>(redSpawns)));

        List<SpawnPoint> blueSpawns = List.of(
                new SpawnPoint(-100, 100, 0, 0f, 0f, "minecraft:overworld"),
                new SpawnPoint(-105, 100, 0, 0f, 0f, "minecraft:overworld"),
                new SpawnPoint(-110, 100, 0, 0f, 0f, "minecraft:overworld"),
                new SpawnPoint(-115, 100, 0, 0f, 0f, "minecraft:overworld")
        );
        config.teams.put("blue", new TeamConfig("Ледяные драконы", "AQUA", new ArrayList<>(blueSpawns)));

        List<SpawnPoint> greenSpawns = List.of(
                new SpawnPoint(0, 100, 100, 0f, 0f, "minecraft:overworld"),
                new SpawnPoint(0, 100, 105, 0f, 0f, "minecraft:overworld"),
                new SpawnPoint(0, 100, 110, 0f, 0f, "minecraft:overworld"),
                new SpawnPoint(0, 100, 115, 0f, 0f, "minecraft:overworld")
        );
        config.teams.put("green", new TeamConfig("Лесные стражи", "DARK_GREEN", new ArrayList<>(greenSpawns)));

        List<SpawnPoint> yellowSpawns = List.of(
                new SpawnPoint(0, 100, -100, 0f, 0f, "minecraft:overworld"),
                new SpawnPoint(0, 100, -105, 0f, 0f, "minecraft:overworld"),
                new SpawnPoint(0, 100, -110, 0f, 0f, "minecraft:overworld"),
                new SpawnPoint(0, 100, -115, 0f, 0f, "minecraft:overworld")
        );
        config.teams.put("yellow", new TeamConfig("Пушистые печеньки", "YELLOW", new ArrayList<>(yellowSpawns)));

        return config;
    }
}
