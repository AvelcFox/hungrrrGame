package com.avelc.cgc.core.bootstrap;

import com.avelc.cgc.core.api.CompetitiveGameCore;
import com.avelc.cgc.core.api.GameMode;
import com.avelc.cgc.core.api.GameModeDescriptor;
import com.avelc.cgc.core.configuration.ConfigNode;
import com.avelc.cgc.core.configuration.CoreConfig;
import com.avelc.cgc.core.events.EventBus;
import com.avelc.cgc.core.module.ModuleManager;
import com.avelc.cgc.core.scheduler.TaskScheduler;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.core.sessions.SessionManager;
import com.avelc.cgc.shared.utilities.Preconditions;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public class CompetitiveGameCoreImpl implements CompetitiveGameCore {
    private final CoreConfig config;
    private final EventBus eventBus;
    private final TaskScheduler scheduler;
    private final SessionManager sessionManager;
    private final ModuleManager moduleManager;

    private final Map<String, GameModeDescriptor> gameModeDescriptors = new ConcurrentHashMap<>();
    private final Map<String, Supplier<GameMode>> gameModeFactories = new ConcurrentHashMap<>();

    public CompetitiveGameCoreImpl(CoreConfig config) {
        this.config = config != null ? config : new CoreConfig();
        this.eventBus = new EventBus();
        this.scheduler = new TaskScheduler();
        this.sessionManager = new SessionManager(this.eventBus, this.scheduler);
        this.moduleManager = new ModuleManager(this);
    }

    @Override
    public SessionManager getSessionManager() {
        return sessionManager;
    }

    @Override
    public EventBus getEventBus() {
        return eventBus;
    }

    @Override
    public TaskScheduler getScheduler() {
        return scheduler;
    }

    @Override
    public ModuleManager getModuleManager() {
        return moduleManager;
    }

    @Override
    public CoreConfig getCoreConfig() {
        return config;
    }

    @Override
    public void registerGameMode(GameModeDescriptor descriptor, Supplier<GameMode> factory) {
        Preconditions.checkNotNull(descriptor, "descriptor cannot be null");
        Preconditions.checkNotNull(factory, "factory cannot be null");
        String id = descriptor.getId().toLowerCase(Locale.ROOT);
        gameModeDescriptors.put(id, descriptor);
        gameModeFactories.put(id, factory);
    }

    @Override
    public Optional<GameModeDescriptor> getGameModeDescriptor(String id) {
        if (id == null) return Optional.empty();
        return Optional.ofNullable(gameModeDescriptors.get(id.toLowerCase(Locale.ROOT)));
    }

    @Override
    public Collection<GameModeDescriptor> getRegisteredGameModes() {
        return Collections.unmodifiableCollection(gameModeDescriptors.values());
    }

    @Override
    public GameSession createSession(String gameModeId, ConfigNode sessionConfig) {
        Supplier<GameMode> factory = gameModeFactories.get(gameModeId.toLowerCase(Locale.ROOT));
        if (factory == null) {
            throw new IllegalArgumentException("Unknown game mode: " + gameModeId);
        }
        return sessionManager.createSession(gameModeId, factory.get(), sessionConfig);
    }

    @Override
    public GameSession createSession(String customId, String gameModeId, ConfigNode sessionConfig) {
        Supplier<GameMode> factory = gameModeFactories.get(gameModeId.toLowerCase(Locale.ROOT));
        if (factory == null) {
            throw new IllegalArgumentException("Unknown game mode: " + gameModeId);
        }
        return sessionManager.createSession(customId, gameModeId, factory.get(), sessionConfig);
    }

    @Override
    public void tick() {
        scheduler.tick();
        sessionManager.tickAllSessions();
    }

    @Override
    public void shutdown() {
        sessionManager.cleanup();
        moduleManager.cleanup();
        scheduler.cleanup();
        eventBus.clear();
    }
}
