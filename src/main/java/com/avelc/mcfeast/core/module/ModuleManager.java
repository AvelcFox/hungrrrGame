package com.avelc.mcfeast.core.module;

import com.avelc.mcfeast.core.game.Game;
import com.avelc.mcfeast.core.phase.GamePhase;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

public class ModuleManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("MCFeast-Modules");
    private final Map<String, GameModule> modules = new LinkedHashMap<>();

    public void registerModule(GameModule module) {
        modules.put(module.getId().toLowerCase(Locale.ROOT), module);
        LOGGER.info("Registered module: {} ({}) [Enabled: {}]", module.getName(), module.getId(), module.isEnabled());
    }

    public GameModule getModule(String id) {
        return modules.get(id.toLowerCase(Locale.ROOT));
    }

    public Collection<GameModule> getModules() {
        return Collections.unmodifiableCollection(modules.values());
    }

    public void onServerStart(MinecraftServer server) {
        for (GameModule module : modules.values()) {
            if (module.isEnabled()) {
                try {
                    module.onServerStart(server);
                } catch (Exception e) {
                    LOGGER.error("Error in module {} onServerStart", module.getId(), e);
                }
            }
        }
    }

    public void onServerStop(MinecraftServer server) {
        for (GameModule module : modules.values()) {
            if (module.isEnabled()) {
                try {
                    module.onServerStop(server);
                } catch (Exception e) {
                    LOGGER.error("Error in module {} onServerStop", module.getId(), e);
                }
            }
        }
    }

    public void onGameStart(Game game) {
        for (GameModule module : modules.values()) {
            if (module.isEnabled()) {
                try {
                    module.onGameStart(game);
                } catch (Exception e) {
                    LOGGER.error("Error in module {} onGameStart", module.getId(), e);
                }
            }
        }
    }

    public void onGamePhaseChange(Game game, GamePhase newPhase) {
        for (GameModule module : modules.values()) {
            if (module.isEnabled()) {
                try {
                    module.onGamePhaseChange(game, newPhase);
                } catch (Exception e) {
                    LOGGER.error("Error in module {} onGamePhaseChange", module.getId(), e);
                }
            }
        }
    }

    public void onGameStop(Game game) {
        for (GameModule module : modules.values()) {
            if (module.isEnabled()) {
                try {
                    module.onGameStop(game);
                } catch (Exception e) {
                    LOGGER.error("Error in module {} onGameStop", module.getId(), e);
                }
            }
        }
    }

    public void onTick(MinecraftServer server) {
        for (GameModule module : modules.values()) {
            if (module.isEnabled()) {
                try {
                    module.onTick(server);
                } catch (Exception e) {
                    LOGGER.error("Error in module {} onTick", module.getId(), e);
                }
            }
        }
    }
}
