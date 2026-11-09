package com.avelc.hungrrr.game.hg.mechanics;

import com.avelc.hungrrr.core.team.GameTeam;
import com.avelc.hungrrr.game.hg.HungerGamesGame;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.GameMode;

import java.util.*;

public class LeaderMechanic {
    private final HungerGamesGame game;
    private final Map<UUID, RespawnTask> pendingRespawns = new HashMap<>();

    public LeaderMechanic(HungerGamesGame game) {
        this.game = game;
    }

    private static class RespawnTask {
        final UUID playerUuid;
        final UUID leaderUuid;
        int ticksLeft;

        RespawnTask(UUID playerUuid, UUID leaderUuid, int ticksLeft) {
            this.playerUuid = playerUuid;
            this.leaderUuid = leaderUuid;
            this.ticksLeft = ticksLeft;
        }
    }

    public void tick() {
        if (!game.isRunning()) return;

        Iterator<Map.Entry<UUID, RespawnTask>> it = pendingRespawns.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, RespawnTask> entry = it.next();
            RespawnTask task = entry.getValue();
            task.ticksLeft--;

            ServerPlayerEntity player = game.getServer().getPlayerManager().getPlayer(task.playerUuid);
            if (player == null) {
                it.remove();
                continue;
            }

            GameTeam team = game.getTeamManager().getPlayerTeam(player);
            if (team == null || !team.hasLeader() || !team.getLeaderUuid().equals(task.leaderUuid)) {
                player.sendMessage(Text.literal("Лидер погиб. Выбывание окончательное.").formatted(Formatting.RED), false);
                it.remove();
                continue;
            }

            int secondsRemaining = (task.ticksLeft / 20) + 1;
            if (task.ticksLeft % 20 == 0 && task.ticksLeft > 0) {
                game.getHudManager().sendTitle(
                        player,
                        Text.literal(String.valueOf(secondsRemaining)).formatted(Formatting.YELLOW, Formatting.BOLD),
                        Text.literal("Возрождение возле лидера...").formatted(Formatting.GRAY),
                        0, 25, 5
                );
            }

            if (task.ticksLeft <= 0) {
                it.remove();
                executeRespawn(player, team);
            }
        }
    }

    public void handleDeath(ServerPlayerEntity victim) {
        GameTeam team = game.getTeamManager().getPlayerTeam(victim);
        if (team == null) {
            victim.changeGameMode(GameMode.SPECTATOR);
            return;
        }

        MinecraftServer server = game.getServer();
        UUID victimUuid = victim.getUuid();

        if (team.isLeader(victimUuid)) {
            // Leader died!
            team.setLeaderUuid(null);
            victim.changeGameMode(GameMode.SPECTATOR);

            Text announcement = Text.empty()
                    .append(Text.literal("\n⚡ УБИТ ЛИДЕР ").formatted(Formatting.DARK_RED, Formatting.BOLD))
                    .append(Text.literal(team.getDisplayName()).formatted(team.getColor(), Formatting.BOLD))
                    .append(Text.literal(" (" + victim.getName().getString() + ")!\n").formatted(Formatting.GRAY))
                    .append(Text.literal("Теперь игроки этой команды НЕ возрождаются!\n").formatted(Formatting.RED));

            game.getHudManager().broadcast(announcement);
            game.getHudManager().playSound(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.AMBIENT, 100.0f, 1.0f);
            game.getHudManager().broadcastTitle(
                    Text.literal("ЛИДЕР ПАЛ!").formatted(Formatting.DARK_RED, Formatting.BOLD),
                    Text.literal(team.getDisplayName() + " потеряли лидера").formatted(team.getColor()),
                    5, 40, 10
            );

            // Cancel any pending respawns for this team
            cancelTeamRespawns(team);
        } else {
            // Teammate died
            if (game.isRespawnAllowed() && team.hasLeader()) {
                victim.changeGameMode(GameMode.SPECTATOR);
                int delaySeconds = game.getConfig().respawnDelaySeconds;
                pendingRespawns.put(victimUuid, new RespawnTask(victimUuid, team.getLeaderUuid(), delaySeconds * 20));

                victim.sendMessage(Text.literal("Лидер жив! Возрождение через " + delaySeconds + " секунд...").formatted(Formatting.YELLOW), false);
                game.getHudManager().sendTitle(
                        victim,
                        Text.literal("РЕГЕНЕРАЦИЯ").formatted(Formatting.GOLD, Formatting.BOLD),
                        Text.literal("Возрождение через " + delaySeconds + " сек...").formatted(Formatting.GRAY),
                        5, 30, 5
                );
            } else {
                victim.changeGameMode(GameMode.SPECTATOR);
                victim.sendMessage(Text.literal("Ваш лидер мертв или респавн отключен. Вы выбыли.").formatted(Formatting.RED), false);
            }
        }

        checkTeamElimination(team);
        checkWinCondition();
    }

    private void executeRespawn(ServerPlayerEntity player, GameTeam team) {
        if (!team.hasLeader()) {
            player.sendMessage(Text.literal("Лидер погиб во время отсчета.").formatted(Formatting.RED), false);
            player.changeGameMode(GameMode.SPECTATOR);
            return;
        }

        ServerPlayerEntity leader = game.getServer().getPlayerManager().getPlayer(team.getLeaderUuid());
        if (leader == null || leader.isSpectator()) {
            player.sendMessage(Text.literal("Лидер недоступен. Возрождение отменено.").formatted(Formatting.RED), false);
            player.changeGameMode(GameMode.SPECTATOR);
            return;
        }

        player.changeGameMode(GameMode.SURVIVAL);
        player.teleport(leader.getServerWorld(), leader.getX(), leader.getY(), leader.getZ(), leader.getYaw(), leader.getPitch());
        player.setHealth(player.getMaxHealth());
        player.getHungerManager().setFoodLevel(20);

        game.getHudManager().playSoundToPlayer(player, SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0f, 1.0f);
        player.sendMessage(Text.literal("Вы возродились рядом с лидером!").formatted(Formatting.GREEN, Formatting.BOLD), false);
    }

    public void cancelTeamRespawns(GameTeam team) {
        pendingRespawns.values().removeIf(task -> team.contains(task.playerUuid));
    }

    public void clearAllRespawns() {
        pendingRespawns.clear();
    }

    public void checkTeamElimination(GameTeam team) {
        boolean anyAlive = false;
        MinecraftServer server = game.getServer();
        for (UUID memberUuid : team.getMemberUuids()) {
            ServerPlayerEntity p = server.getPlayerManager().getPlayer(memberUuid);
            if (p != null && !p.isSpectator()) {
                anyAlive = true;
                break;
            }
        }
        if (!anyAlive && !pendingRespawns.values().stream().anyMatch(t -> team.contains(t.playerUuid))) {
            team.setEliminated(true);
        }
    }

    public void checkWinCondition() {
        if (!game.isRunning()) return;

        List<GameTeam> activeTeams = new ArrayList<>();
        for (GameTeam team : game.getTeamManager().getAllTeams()) {
            if (team.getMemberUuids().isEmpty()) continue;
            checkTeamElimination(team);
            if (!team.isEliminated()) {
                activeTeams.add(team);
            }
        }

        if (activeTeams.size() == 1) {
            GameTeam winner = activeTeams.get(0);
            game.handleVictory(winner);
        } else if (activeTeams.isEmpty()) {
            game.handleDraw();
        }
    }
}
