package com.avelc.cgc.core.api;

import com.avelc.cgc.core.configuration.ConfigNode;
import com.avelc.cgc.core.configuration.CoreConfig;
import com.avelc.cgc.core.events.EventBus;
import com.avelc.cgc.core.module.ModuleManager;
import com.avelc.cgc.core.scheduler.TaskScheduler;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.core.sessions.SessionManager;

import java.util.Collection;
import java.util.Optional;
import java.util.function.Supplier;

public interface CompetitiveGameCore {
    SessionManager getSessionManager();
    EventBus getEventBus();
    TaskScheduler getScheduler();
    ModuleManager getModuleManager();
    CoreConfig getCoreConfig();

    void registerGameMode(GameModeDescriptor descriptor, Supplier<GameMode> factory);
    Optional<GameModeDescriptor> getGameModeDescriptor(String id);
    Collection<GameModeDescriptor> getRegisteredGameModes();

    GameSession createSession(String gameModeId, ConfigNode config);
    GameSession createSession(String customId, String gameModeId, ConfigNode config);

    void tick();
    void shutdown();
}
