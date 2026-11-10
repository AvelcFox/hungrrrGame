package com.avelc.mcfeast.game.hg;

import com.avelc.mcfeast.config.ConfigManager;
import com.avelc.mcfeast.config.HungerGamesConfig;
import com.avelc.mcfeast.core.arena.SpawnPoint;
import com.avelc.mcfeast.core.game.AbstractGame;
import com.avelc.mcfeast.core.game.GameState;
import com.avelc.mcfeast.core.module.ModuleManager;
import com.avelc.mcfeast.core.team.GameTeam;
import com.avelc.mcfeast.game.hg.mechanics.CompassTracker;
import com.avelc.mcfeast.game.hg.mechanics.LeaderMechanic;
import com.avelc.mcfeast.game.hg.mechanics.NetherPortalBlocker;
import com.avelc.mcfeast.game.hg.phases.CountdownPhase;
import com.avelc.mcfeast.game.hg.phases.GracePhase;
import com.avelc.mcfeast.game.hg.phases.PvPPhase;
import com.avelc.mcfeast.game.hg.phases.NetherOpenPhase;
import com.avelc.mcfeast.game.hg.phases.PreSuddenDeathPhase;
import com.avelc.mcfeast.game.hg.phases.SuddenDeathPhase;
import com.avelc.mcfeast.game.hg.spectator.SpectatorManager;
import com.avelc.mcfeast.lobby.LobbyGuiManager;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.GameMode;
import net.minecraft.world.GameRules;

import java.util.Map;

public class HungerGamesGame extends AbstractGame {
    private static HungerGamesGame instance;

    private final HungerGamesConfig config;
    private final LeaderMechanic leaderMechanic;
    private final CompassTracker compassTracker;
    private final NetherPortalBlocker portalBlocker;
    private final SpectatorManager spectatorManager;

    public HungerGamesGame(MinecraftServer server, ModuleManager moduleManager) {
        super("hg", "Hunger Games", server, moduleManager);
        instance = this;
        this.config = ConfigManager.getConfig();
        this.leaderMechanic = new LeaderMechanic(this);
        this.compassTracker = new CompassTracker(this);
        this.portalBlocker = new NetherPortalBlocker(this);
        this.spectatorManager = new SpectatorManager(this);

        initTeamsFromConfig();
    }

    public static HungerGamesGame getInstance() {
        return instance;
    }

    public SpectatorManager getSpectatorManager() {
        return spectatorManager;
    }

    public HungerGamesConfig getConfig() {
        return config;
    }

    public LeaderMechanic getLeaderMechanic() {
        return leaderMechanic;
    }

    public void initTeamsFromConfig() {
        for (Map.Entry<String, HungerGamesConfig.TeamConfig> entry : config.teams.entrySet()) {
            String id = entry.getKey();
            HungerGamesConfig.TeamConfig tc = entry.getValue();
            Formatting color = parseColor(tc.color);

            GameTeam team = teamManager.getTeam(id);
            if (team == null) {
                team = new GameTeam(id, tc.displayName, color);
                teamManager.registerTeam(team);
            } else {
                team.setDisplayName(tc.displayName);
                team.setColor(color);
            }

            for (int i = 0; i < tc.spawns.size(); i++) {
                team.setSpawn(i, tc.spawns.get(i));
            }
        }
    }

    private Formatting parseColor(String colorName) {
        if (colorName == null) return Formatting.WHITE;
        try {
            return Formatting.valueOf(colorName.toUpperCase());
        } catch (IllegalArgumentException e) {
            return Formatting.WHITE;
        }
    }

    @Override
    public void start() {
        if (isRunning()) {
            return;
        }

        for (GameTeam team : teamManager.getAllTeams()) {
            if (!team.getMemberUuids().isEmpty() && !team.hasLeader()) {
                hudManager.broadcast(Text.literal("§cОШИБКА: У команды " + team.getDisplayName() + " нет лидера!"));
                return;
            }
        }

        phaseManager.clearPhases();
        leaderMechanic.clearAllRespawns();

        int graceSec = config.debugMode ? config.debugPhaseSeconds : config.graceTimeSeconds;
        int pvpSec = config.debugMode ? config.debugPhaseSeconds : config.pvpBeforeNetherSeconds;
        int netherSec = config.debugMode ? config.debugPhaseSeconds : config.netherOpenDurationSeconds;
        int preSuddenDeathSec = config.debugMode ? config.debugPhaseSeconds : config.preSuddenDeathSeconds;

        phaseManager.addPhase(new CountdownPhase(this));
        phaseManager.addPhase(new GracePhase(this, graceSec));
        phaseManager.addPhase(new PvPPhase(this, pvpSec));
        phaseManager.addPhase(new NetherOpenPhase(this, netherSec));
        phaseManager.addPhase(new PreSuddenDeathPhase(this, preSuddenDeathSec));
        phaseManager.addPhase(new SuddenDeathPhase(this));

        moduleManager.onGameStart(this);
        phaseManager.start();
    }

    @Override
    public void stop() {
        state = GameState.STOPPED;
        phaseManager.clearPhases();
        leaderMechanic.clearAllRespawns();

        server.getGameRules().get(GameRules.DO_IMMEDIATE_RESPAWN).set(false, server);
        server.getGameRules().get(GameRules.KEEP_INVENTORY).set(false, server);

        arenaManager.resetBorder();
        spectatorManager.clearAll();

        SpawnPoint lobbySpawn = config.lobbySpawn != null ? config.lobbySpawn : new SpawnPoint(0.5, 65.0, 0.5, 0, 0, config.lobbyDimension);
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            player.removeStatusEffect(StatusEffects.SLOWNESS);
            player.removeStatusEffect(StatusEffects.JUMP_BOOST);
            player.removeStatusEffect(StatusEffects.MINING_FATIGUE);
            player.removeStatusEffect(StatusEffects.POISON);
            player.removeStatusEffect(StatusEffects.WITHER);
            player.setFireTicks(0);
            lobbySpawn.teleport(player);
            if (!player.isCreative()) {
                player.changeGameMode(GameMode.ADVENTURE);
            }
            LobbyGuiManager.giveLobbyItems(player);
        }

        hudManager.hideBossBar();
        hudManager.broadcast(Text.literal("§cИгра остановлена. Все игроки телепортированы в Лобби."));

        moduleManager.onGameStop(this);
    }

    @Override
    public void onPlayerJoin(ServerPlayerEntity player) {
        super.onPlayerJoin(player);
        if (!isRunning()) {
            SpawnPoint lobbySpawn = config.lobbySpawn != null ? config.lobbySpawn : new SpawnPoint(0.5, 65.0, 0.5, 0, 0, config.lobbyDimension);
            lobbySpawn.teleport(player);
            if (!player.isCreative()) {
                player.changeGameMode(GameMode.ADVENTURE);
            }
            LobbyGuiManager.giveLobbyItems(player);
        } else {
            GameTeam team = teamManager.getPlayerTeam(player);
            if (team != null && team.hasLeader() && team.getLeaderUuid() != null) {
                ServerPlayerEntity leader = server.getPlayerManager().getPlayer(team.getLeaderUuid());
                if (leader != null && leader.isAlive()) {
                    player.teleport(leader.getServerWorld(), leader.getX(), leader.getY(), leader.getZ(), leader.getYaw(), leader.getPitch());
                    player.changeGameMode(GameMode.SURVIVAL);
                    player.sendMessage(Text.literal("✦ Вы переподключились к матчу и телепортированы к лидеру!").formatted(Formatting.GREEN), false);
                } else {
                    spectatorManager.registerSpectator(player);
                    player.sendMessage(Text.literal("§cЛидер вашей команды погиб! Вы в режиме зрителя.").formatted(Formatting.RED), false);
                }
            } else {
                spectatorManager.registerSpectator(player);
                player.sendMessage(Text.literal("§eИдет турнирный матч. Вы переведены в режим зрителя.").formatted(Formatting.YELLOW), false);
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        leaderMechanic.tick();
        spectatorManager.tick(server);
    }

    @Override
    public void onPlayerDeath(ServerPlayerEntity player) {
        leaderMechanic.handleDeath(player);
    }

    @Override
    public boolean onPlayerUseItem(ServerPlayerEntity player, ItemStack stack, Hand hand) {
        return compassTracker.handleUseItem(player, stack, hand);
    }

    @Override
    public boolean onPlayerPortal(ServerPlayerEntity player) {
        return portalBlocker.handlePortal(player);
    }

    public void handleVictory(GameTeam winningTeam) {
        state = GameState.ENDING;

        Text winTitle = Text.literal("ПОБЕДА!").formatted(Formatting.GOLD, Formatting.BOLD);
        Text winSubtitle = Text.literal("Команда ").formatted(Formatting.YELLOW)
                .append(Text.literal(winningTeam.getDisplayName()).formatted(winningTeam.getColor(), Formatting.BOLD))
                .append(Text.literal(" победила!"));

        hudManager.broadcastTitle(winTitle, winSubtitle, 10, 100, 20);
        hudManager.broadcast(Text.literal("\n§6§l🏆 ПОБЕДА КОМАНДЫ ")
                .append(Text.literal(winningTeam.getDisplayName()).formatted(winningTeam.getColor(), Formatting.BOLD))
                .append(Text.literal("! ПОЗДРАВЛЯЕМ!\n")));

        hudManager.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.MASTER, 1.0f, 1.0f);

        stop();
    }

    public void handleDraw() {
        state = GameState.ENDING;
        hudManager.broadcastTitle(
                Text.literal("НИЧЬЯ!").formatted(Formatting.GRAY, Formatting.BOLD),
                Text.literal("Все команды выбыли").formatted(Formatting.WHITE),
                10, 80, 20
        );
        stop();
    }
}
