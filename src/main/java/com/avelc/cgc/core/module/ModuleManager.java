package com.avelc.cgc.core.module;

import com.avelc.cgc.core.api.CompetitiveGameCore;
import com.avelc.cgc.core.configuration.ConfigNode;
import com.avelc.cgc.core.events.EventBus;
import com.avelc.cgc.shared.contracts.Cleanable;
import com.avelc.cgc.shared.utilities.Preconditions;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ModuleManager implements Cleanable {
    private final CompetitiveGameCore core;
    private final Map<String, CGCModule> modules = new LinkedHashMap<>();
    private final Map<String, ModuleState> states = new ConcurrentHashMap<>();
    private final Map<String, ConfigNode> moduleConfigs = new ConcurrentHashMap<>();

    public ModuleManager(CompetitiveGameCore core) {
        this.core = Preconditions.checkNotNull(core, "core cannot be null");
    }

    public synchronized void registerModule(CGCModule module) {
        Preconditions.checkNotNull(module, "module cannot be null");
        String id = module.getDescriptor().getId();
        modules.put(id, module);
        states.put(id, ModuleState.REGISTERED);

        ModuleContext ctx = createContext(id);
        try {
            module.onRegister(ctx);
        } catch (Throwable t) {
            states.put(id, ModuleState.FAILED);
            System.err.printf("[ModuleManager] Error registering module %s: %s%n", id, t.getMessage());
        }
    }

    public synchronized void initializeAll() {
        for (Map.Entry<String, CGCModule> entry : modules.entrySet()) {
            String id = entry.getKey();
            CGCModule mod = entry.getValue();
            if (states.get(id) == ModuleState.REGISTERED) {
                try {
                    checkDependencies(mod.getDescriptor());
                    mod.onInitialize(createContext(id));
                    states.put(id, ModuleState.INITIALIZED);
                } catch (Throwable t) {
                    states.put(id, ModuleState.FAILED);
                    System.err.printf("[ModuleManager] Error initializing module %s: %s%n", id, t.getMessage());
                }
            }
        }
    }

    public synchronized void activateAll() {
        for (Map.Entry<String, CGCModule> entry : modules.entrySet()) {
            String id = entry.getKey();
            CGCModule mod = entry.getValue();
            if (states.get(id) == ModuleState.INITIALIZED) {
                try {
                    mod.onActivate(createContext(id));
                    states.put(id, ModuleState.ACTIVE);
                } catch (Throwable t) {
                    states.put(id, ModuleState.FAILED);
                    System.err.printf("[ModuleManager] Error activating module %s: %s%n", id, t.getMessage());
                }
            }
        }
    }

    public synchronized void stopAll() {
        List<CGCModule> reversed = new ArrayList<>(modules.values());
        Collections.reverse(reversed);
        for (CGCModule mod : reversed) {
            String id = mod.getDescriptor().getId();
            if (states.get(id) == ModuleState.ACTIVE) {
                try {
                    mod.onStop(createContext(id));
                    states.put(id, ModuleState.STOPPED);
                } catch (Throwable t) {
                    System.err.printf("[ModuleManager] Error stopping module %s: %s%n", id, t.getMessage());
                }
            }
        }
    }

    private void checkDependencies(ModuleDescriptor descriptor) {
        for (String dep : descriptor.getDependencies()) {
            if (!modules.containsKey(dep)) {
                throw new IllegalStateException("Missing dependency for module " + descriptor.getId() + ": " + dep);
            }
        }
    }

    private ModuleContext createContext(String moduleId) {
        return new ModuleContext() {
            @Override
            public CompetitiveGameCore getCore() {
                return core;
            }

            @Override
            public EventBus getEventBus() {
                return core.getEventBus();
            }

            @Override
            public ConfigNode getModuleConfig(String id) {
                return moduleConfigs.computeIfAbsent(id, k -> new ConfigNode());
            }
        };
    }

    public Optional<CGCModule> getModule(String id) {
        return Optional.ofNullable(modules.get(id));
    }

    public ModuleState getModuleState(String id) {
        return states.getOrDefault(id, ModuleState.STOPPED);
    }

    @Override
    public void cleanup() {
        stopAll();
        for (CGCModule mod : modules.values()) {
            try {
                mod.onUnload(createContext(mod.getDescriptor().getId()));
            } catch (Exception ignored) {}
        }
        modules.clear();
        states.clear();
    }
}
