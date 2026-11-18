package com.avelc.cgc.core.bootstrap;

import com.avelc.cgc.core.api.CompetitiveGameCore;
import com.avelc.cgc.core.configuration.CoreConfig;

public final class CGCBootstrap {
    private static volatile CompetitiveGameCore instance;

    private CGCBootstrap() {}

    public static CompetitiveGameCore create(CoreConfig config) {
        CompetitiveGameCore core = new CompetitiveGameCoreImpl(config);
        instance = core;
        return core;
    }

    public static CompetitiveGameCore getInstance() {
        return instance;
    }

    public static void setInstance(CompetitiveGameCore core) {
        instance = core;
    }
}
