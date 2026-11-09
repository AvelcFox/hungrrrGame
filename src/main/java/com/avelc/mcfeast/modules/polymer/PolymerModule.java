package com.avelc.mcfeast.modules.polymer;

import com.avelc.mcfeast.core.game.Game;
import com.avelc.mcfeast.core.module.GameModule;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Polymer Integration Module (Server-side custom items, entities, blocks).
 * Disabled by default.
 */
public class PolymerModule implements GameModule {
    private static final Logger LOGGER = LoggerFactory.getLogger("MCFeast-Polymer");
    private boolean enabled = false;
    private boolean modPresent = false;

    @Override
    public String getId() {
        return "polymer";
    }

    @Override
    public String getName() {
        return "Polymer Virtual Model Integration";
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    @Override
    public void onServerStart(MinecraftServer server) {
        this.modPresent = FabricLoader.getInstance().isModLoaded("polymer-core");
        if (enabled) {
            if (modPresent) {
                LOGGER.info("Polymer is loaded and module is active.");
                registerPolymerContent();
            } else {
                LOGGER.warn("Polymer module is enabled, but polymer-core is not present on the classpath.");
            }
        } else {
            LOGGER.info("Polymer module is currently disabled by configuration.");
        }
    }

    @Override
    public void onGameStart(Game game) {
        if (!enabled || !modPresent) return;
    }

    @Override
    public void onGameStop(Game game) {
        if (!enabled || !modPresent) return;
    }

    private void registerPolymerContent() {
        LOGGER.info("Polymer hooks initialized.");
    }
}
