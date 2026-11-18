package com.avelc.cgc.core.module;

public interface CGCModule {
    ModuleDescriptor getDescriptor();
    ModuleState getState();

    void onRegister(ModuleContext context);
    void onInitialize(ModuleContext context);
    void onActivate(ModuleContext context);
    void onStop(ModuleContext context);
    void onUnload(ModuleContext context);
}
