package com.avelc.mcfeast.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public class ConfigManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("MCFeast-Config");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static HungerGamesConfig config;

    public static HungerGamesConfig getConfig() {
        if (config == null) {
            loadConfig();
        }
        return config;
    }

    public static void loadConfig() {
        Path configDir = FabricLoader.getInstance().getConfigDir().resolve("mcfeast");
        Path configFile = configDir.resolve("hungergames.json");

        try {
            if (!Files.exists(configDir)) {
                Files.createDirectories(configDir);
            }

            if (Files.exists(configFile)) {
                try (Reader reader = Files.newBufferedReader(configFile)) {
                    config = GSON.fromJson(reader, HungerGamesConfig.class);
                    LOGGER.info("MCFeast Hunger Games configuration loaded successfully.");
                }
            } else {
                config = HungerGamesConfig.createDefault();
                saveConfig();
                LOGGER.info("Default MCFeast Hunger Games configuration generated.");
            }
        } catch (Exception e) {
            LOGGER.error("Failed to load Hunger Games configuration, using defaults.", e);
            config = HungerGamesConfig.createDefault();
        }
    }

    public static void saveConfig() {
        if (config == null) return;
        Path configDir = FabricLoader.getInstance().getConfigDir().resolve("mcfeast");
        Path configFile = configDir.resolve("hungergames.json");

        try {
            if (!Files.exists(configDir)) {
                Files.createDirectories(configDir);
            }
            try (Writer writer = Files.newBufferedWriter(configFile)) {
                GSON.toJson(config, writer);
            }
        } catch (Exception e) {
            LOGGER.error("Failed to save Hunger Games configuration.", e);
        }
    }
}
