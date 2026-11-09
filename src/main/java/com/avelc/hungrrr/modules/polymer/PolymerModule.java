package com.avelc.hungrrr.modules.polymer;

import com.avelc.hungrrr.core.game.Game;
import com.avelc.hungrrr.core.module.GameModule;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Polymer Integration Module (Server-side custom items, entities, blocks).
 * By user specification, this module is disabled by default.
 * When enabled, it provides entrypoints for server-side custom models and polymer resources.
 */
public class PolymerModule implements GameModule {
    private static final Logger LOGGER = LoggerFactory.getLogger("Hungrrr-Polymer");
    private boolean enabled = false; // Disabled by default as requested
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
        // Game-specific polymer logic (e.g. custom loot models, cosmetic crowns for leaders)
    }

    @Override
    public void onGameStop(Game game) {
        if (!enabled || !modPresent) return;
        // Cleanup polymer effects
    }

    private void registerPolymerContent() {
        // Placeholder for future Polymer virtual item/block/model registrations
        LOGGER.info("Polymer hooks initialized.");
    }
}
