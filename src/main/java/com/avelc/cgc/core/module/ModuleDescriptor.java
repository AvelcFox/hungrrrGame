package com.avelc.cgc.core.module;

import java.util.Collections;
import java.util.List;

public class ModuleDescriptor {
    private final String id;
    private final String name;
    private final String version;
    private final List<String> dependencies;

    public ModuleDescriptor(String id, String name, String version, List<String> dependencies) {
        this.id = id;
        this.name = name;
        this.version = version;
        this.dependencies = dependencies != null ? dependencies : Collections.emptyList();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getVersion() {
        return version;
    }

    public List<String> getDependencies() {
        return Collections.unmodifiableList(dependencies);
    }
}
