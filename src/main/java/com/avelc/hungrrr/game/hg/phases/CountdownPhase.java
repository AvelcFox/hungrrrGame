package com.avelc.hungrrr.game.hg.phases;

import com.avelc.hungrrr.core.arena.SpawnPoint;
import com.avelc.hungrrr.core.game.Game;
import com.avelc.hungrrr.core.game.GameState;
import com.avelc.hungrrr.core.phase.GamePhase;
import com.avelc.hungrrr.core.team.GameTeam;
import com.avelc.hungrrr.game.hg.HungerGamesGame;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.GameMode;
import net.minecraft.world.GameRules;

import java.util.HashMap;
import java.util.Map;

public class CountdownPhase implements GamePhase {
    private final HungerGamesGame game;
    private final int totalTicks = 15 * 20; // 15 seconds

    public CountdownPhase(HungerGamesGame game) {
        this.game = game;
    }

    @Override
    public String getName() {
        return "Подготовка";
    }

    @Override
    public int getDurationTicks() {
        return totalTicks;
    }

    @Override
    public boolean isIndefinite() {
        return false;
    }

    @Override
    public void onStart(Game g) {
        game.setState(GameState.STARTING);
        game.setPvpEnabled(false);
        game.setNetherAllowed(false);
        game.setRespawnAllowed(true);

        // Apply GameRules
        game.getServer().getGameRules().get(GameRules.DO_IMMEDIATE_RESPAWN).set(true, game.getServer());
        game.getServer().getGameRules().get(GameRules.KEEP_INVENTORY).set(true, game.getServer());

        // Reset and center worldborder
        game.getArenaManager().configureBorder(
                game.getConfig().centerX,
                game.getConfig().centerZ,
                game.getConfig().startSize
        );

        // Teleport players to team pedestals & freeze them
        Map<String, Integer> teamSlotIndex = new HashMap<>();

        for (ServerPlayerEntity player : game.getServer().getPlayerManager().getPlayerList()) {
            GameTeam team = game.getTeamManager().getPlayerTeam(player);
            if (team != null) {
                int slot = teamSlotIndex.getOrDefault(team.getId(), 0);
                SpawnPoint spawn = team.getSpawn(slot);
                teamSlotIndex.put(team.getId(), slot + 1);

                player.changeGameMode(GameMode.SURVIVAL);
                if (spawn != null) {
                    spawn.teleport(player);
                }

                // Freeze player
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 999 * 20, 254, false, false, false));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, 999 * 20, 249, false, false, false));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 999 * 20, 254, false, false, false));
                player.setHealth(player.getMaxHealth());
                player.getHungerManager().setFoodLevel(10);
            } else {
                player.changeGameMode(GameMode.SPECTATOR);
            }
        }

        // Show HUD
        game.getHudManager().showBossBar();
        game.getHudManager().updateBossBar(
                Text.literal("Приготовьтесь к игре...").formatted(Formatting.GOLD, Formatting.BOLD),
                1.0f,
                BossBar.Color.YELLOW
        );

        // Step 1: Prepare
        game.getHudManager().broadcastTitle(
                Text.literal("ПРИГОТОВЬТЕСЬ").formatted(Formatting.YELLOW, Formatting.BOLD),
                Text.literal("Читайте правила в чате!").formatted(Formatting.GRAY),
                10, 40, 10
        );
        game.getHudManager().broadcast(Text.literal("\n§8========================================"));
        game.getHudManager().broadcast(Text.literal("             §6§lHUNGER GAMES"));
        game.getHudManager().broadcast(Text.literal("§8========================================\n"));
        game.getHudManager().playSound(SoundEvents.UI_BUTTON_CLICK, SoundCategory.MASTER, 1.0f, 1.0f);
    }

    @Override
    public void onTick(Game g, int ticksRemaining) {
        int secondsRemaining = ticksRemaining / 20;
        float progress = (float) ticksRemaining / totalTicks;
        game.getHudManager().updateBossBar(
                Text.literal("Старт через: " + secondsRemaining + "с").formatted(Formatting.YELLOW),
                progress,
                BossBar.Color.YELLOW
        );

        // Ticks milestones:
        // 10s left (tick 200) -> Peace time announcement
        if (ticksRemaining == 200) {
            game.getHudManager().broadcastTitle(
                    Text.literal("МИРНОЕ ВРЕМЯ").formatted(Formatting.GREEN, Formatting.BOLD),
                    Text.literal("PvP отключено первые 5 минут").formatted(Formatting.GRAY),
                    5, 40, 10
            );
            game.getHudManager().broadcast(Text.literal("§a§lЭТАП 1: РАЗВИТИЕ\n§e1. §fPvP отключено.\n§e2. §fВещи не выпадают."));
            game.getHudManager().playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.MASTER, 1.0f, 1.0f);
        }

        // 6s left (tick 120) -> Leader announcement
        if (ticksRemaining == 120) {
            game.getHudManager().broadcastTitle(
                    Text.literal("ЗАЩИЩАЙ ЛИДЕРА").formatted(Formatting.DARK_RED, Formatting.BOLD),
                    Text.literal("Смерть лидера = Перма-смерть").formatted(Formatting.RED),
                    5, 40, 10
            );
            game.getHudManager().broadcast(Text.literal("§c§lГЛАВНОЕ ПРАВИЛО\n§4§lЛИДЕР §f— это жизнь команды!\n§cУмрет Лидер — возрождения отключатся!"));
            game.getHudManager().playSound(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), SoundCategory.MASTER, 1.0f, 1.5f);
        }

        // 3s, 2s, 1s countdown
        if (ticksRemaining == 60) {
            playCountdown(3);
        } else if (ticksRemaining == 40) {
            playCountdown(2);
        } else if (ticksRemaining == 20) {
            playCountdown(1);
        }
    }

    private void playCountdown(int number) {
        game.getHudManager().broadcastTitle(
                Text.literal(String.valueOf(number)).formatted(Formatting.RED, Formatting.BOLD),
                Text.literal(""),
                0, 20, 5
        );
        game.getHudManager().broadcast(Text.literal("§eСтарт через: §c§l" + number + "..."));
        game.getHudManager().playSound(SoundEvents.UI_BUTTON_CLICK, SoundCategory.MASTER, 2.0f, 1.2f);
    }

    @Override
    public void onEnd(Game g) {
        game.setState(GameState.RUNNING);

        // Remove potion effects, give compass
        for (ServerPlayerEntity player : game.getServer().getPlayerManager().getPlayerList()) {
            GameTeam team = game.getTeamManager().getPlayerTeam(player);
            if (team != null) {
                player.removeStatusEffect(StatusEffects.SLOWNESS);
                player.removeStatusEffect(StatusEffects.JUMP_BOOST);
                player.removeStatusEffect(StatusEffects.MINING_FATIGUE);

                // Give compass
                ItemStack compass = new ItemStack(Items.COMPASS);
                compass.set(net.minecraft.component.DataComponentTypes.CUSTOM_NAME,
                        Text.literal("Трекер лидера / арены").formatted(Formatting.GOLD));
                player.giveItemStack(compass);
            }
        }

        game.getHudManager().broadcast(Text.literal("\n§a§lИГРА НАЧАЛАСЬ! ВПЕРЕД!\n"));
        game.getHudManager().playSound(SoundEvents.ENTITY_ENDER_DRAGON_GROWL, SoundCategory.MASTER, 1.0f, 1.0f);
    }
}
