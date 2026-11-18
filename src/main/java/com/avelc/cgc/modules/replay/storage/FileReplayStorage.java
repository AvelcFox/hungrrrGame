package com.avelc.cgc.modules.replay.storage;

import com.avelc.cgc.modules.replay.model.ReplayManifest;
import com.avelc.cgc.modules.replay.model.ReplayMetadata;
import com.avelc.cgc.shared.utilities.Preconditions;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class FileReplayStorage implements ReplayStorage {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path rootDir;

    public FileReplayStorage(Path rootDir) {
        this.rootDir = Preconditions.checkNotNull(rootDir, "rootDir cannot be null");
        try {
            Files.createDirectories(rootDir);
        } catch (IOException e) {
            throw new StorageException("Failed to initialize replay directory: " + rootDir, e);
        }
    }

    private Path getReplayDir(String replayId) {
        return rootDir.resolve(replayId);
    }

    @Override
    public synchronized void saveReplay(String replayId, ReplayManifest manifest, ReplayMetadata metadata,
                                        byte[] eventsData, byte[] snapshotsData) throws StorageException {
        Preconditions.checkNotNull(replayId, "replayId cannot be null");
        Path dir = getReplayDir(replayId);
        try {
            Files.createDirectories(dir);

            if (manifest != null) {
                Files.writeString(dir.resolve("manifest.json"), GSON.toJson(manifest), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            }
            if (metadata != null) {
                Files.writeString(dir.resolve("metadata.json"), GSON.toJson(metadata), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            }
            if (eventsData != null) {
                Files.write(dir.resolve("events.dat"), eventsData, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            }
            if (snapshotsData != null) {
                Files.write(dir.resolve("snapshots.dat"), snapshotsData, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            }
        } catch (IOException e) {
            throw new StorageException("Failed to save replay to " + dir, e);
        }
    }

    @Override
    public Optional<ReplayManifest> loadManifest(String replayId) throws StorageException {
        Path path = getReplayDir(replayId).resolve("manifest.json");
        if (!Files.exists(path)) return Optional.empty();
        try (Reader reader = Files.newBufferedReader(path)) {
            return Optional.ofNullable(GSON.fromJson(reader, ReplayManifest.class));
        } catch (IOException e) {
            throw new StorageException("Failed to read replay manifest: " + path, e);
        }
    }

    @Override
    public Optional<ReplayMetadata> loadMetadata(String replayId) throws StorageException {
        Path path = getReplayDir(replayId).resolve("metadata.json");
        if (!Files.exists(path)) return Optional.empty();
        try (Reader reader = Files.newBufferedReader(path)) {
            return Optional.ofNullable(GSON.fromJson(reader, ReplayMetadata.class));
        } catch (IOException e) {
            throw new StorageException("Failed to read replay metadata: " + path, e);
        }
    }

    @Override
    public byte[] loadEvents(String replayId) throws StorageException {
        Path path = getReplayDir(replayId).resolve("events.dat");
        if (!Files.exists(path)) return new byte[0];
        try {
            return Files.readAllBytes(path);
        } catch (IOException e) {
            throw new StorageException("Failed to read replay events: " + path, e);
        }
    }

    @Override
    public byte[] loadSnapshots(String replayId) throws StorageException {
        Path path = getReplayDir(replayId).resolve("snapshots.dat");
        if (!Files.exists(path)) return new byte[0];
        try {
            return Files.readAllBytes(path);
        } catch (IOException e) {
            throw new StorageException("Failed to read replay snapshots: " + path, e);
        }
    }

    @Override
    public boolean exists(String replayId) {
        if (replayId == null) return false;
        Path dir = getReplayDir(replayId);
        return Files.isDirectory(dir) && Files.exists(dir.resolve("manifest.json"));
    }

    @Override
    public List<String> listReplayIds() {
        if (!Files.exists(rootDir)) return Collections.emptyList();
        try (Stream<Path> stream = Files.list(rootDir)) {
            return stream.filter(Files::isDirectory)
                    .map(p -> p.getFileName().toString())
                    .collect(Collectors.toList());
        } catch (IOException e) {
            return Collections.emptyList();
        }
    }

    @Override
    public boolean deleteReplay(String replayId) {
        Path dir = getReplayDir(replayId);
        if (!Files.exists(dir)) return false;
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder())
                    .forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException ignored) {}
                    });
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}
