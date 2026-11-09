package com.avelc.hungrrr.core.game;

import com.avelc.hungrrr.core.arena.ArenaManager;
import com.avelc.hungrrr.core.hud.HudManager;
import com.avelc.hungrrr.core.module.ModuleManager;
import com.avelc.hungrrr.core.phase.PhaseManager;
import com.avelc.hungrrr.core.team.TeamManager;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;

public abstract class AbstractGame implements Game {
    protected final String id;
    protected final String displayName;
    protected final MinecraftServer server;
    protected final PhaseManager phaseManager;
    protected final TeamManager teamManager;
    protected final ArenaManager arenaManager;
    protected final HudManager hudManager;
    protected final ModuleManager moduleManager;

    protected GameState state = GameState.IDLE;
    protected boolean pvpEnabled = false;
    protected boolean netherAllowed = false;
    protected boolean respawnAllowed = true;

    public AbstractGame(String id, String displayName, MinecraftServer server, ModuleManager moduleManager) {
        this.id = id;
        this.displayName = displayName;
        this.server = server;
        this.moduleManager = moduleManager;
        this.phaseManager = new PhaseManager(this);
        this.teamManager = new TeamManager(server);
        this.arenaManager = new ArenaManager(server);
        this.hudManager = new HudManager(server);
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public String getDisplayName() {
        return displayName;
    }

    @Override
    public GameState getState() {
        return state;
    }

    public void setState(GameState state) {
        this.state = state;
    }

    @Override
    public MinecraftServer getServer() {
        return server;
    }

    public PhaseManager getPhaseManager() {
        return phaseManager;
    }

    public TeamManager getTeamManager() {
        return teamManager;
    }

    public ArenaManager getArenaManager() {
        return arenaManager;
    }

    public HudManager getHudManager() {
        return hudManager;
    }

    public ModuleManager getModuleManager() {
        return moduleManager;
    }

    @Override
    public boolean isRunning() {
        return state == GameState.RUNNING || state == GameState.STARTING;
    }

    @Override
    public boolean isPvpEnabled() {
        return pvpEnabled;
    }

    public void setPvpEnabled(boolean pvpEnabled) {
        this.pvpEnabled = pvpEnabled;
    }

    @Override
    public boolean isNetherAllowed() {
        return netherAllowed;
    }

    public void setNetherAllowed(boolean netherAllowed) {
        this.netherAllowed = netherAllowed;
    }

    @Override
    public boolean isRespawnAllowed() {
        return respawnAllowed;
    }

    public void setRespawnAllowed(boolean respawnAllowed) {
        this.respawnAllowed = respawnAllowed;
    }

    @Override
    public void tick() {
        if (state == GameState.RUNNING || state == GameState.STARTING) {
            phaseManager.tick();
        }
    }

    @Override
    public boolean onPlayerDamage(ServerPlayerEntity attacker, ServerPlayerEntity victim) {
        return !pvpEnabled;
    }

    @Override
    public void onPlayerDeath(ServerPlayerEntity player) {
    }

    @Override
    public void onPlayerDisconnect(ServerPlayerEntity player) {
        hudManager.removePlayerFromBossBar(player);
    }

    @Override
    public void onPlayerJoin(ServerPlayerEntity player) {
        teamManager.syncPlayerScoreboardTeam(player);
        if (isRunning()) {
            hudManager.updateBossBarPlayers();
        }
    }

    @Override
    public boolean onPlayerUseItem(ServerPlayerEntity player, ItemStack stack, Hand hand) {
        return false;
    }

    @Override
    public boolean onPlayerPortal(ServerPlayerEntity player) {
        return !netherAllowed;
    }
}
