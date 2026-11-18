package com.avelc.cgc.core.module;

import com.avelc.cgc.core.api.CompetitiveGameCore;
import com.avelc.cgc.core.configuration.ConfigNode;
import com.avelc.cgc.core.events.EventBus;

public interface ModuleContext {
    CompetitiveGameCore getCore();
    EventBus getEventBus();
    ConfigNode getModuleConfig(String moduleId);
}
