package com.avelc.mcfeast.game.hg.phases;

import com.avelc.mcfeast.core.game.Game;
import com.avelc.mcfeast.core.phase.TimedPhase;
import com.avelc.mcfeast.game.hg.HungerGamesGame;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class PreSuddenDeathPhase extends TimedPhase {
    private final HungerGamesGame game;
    private int secondsInPhase = 0;

    public PreSuddenDeathPhase(HungerGamesGame game, int durationSeconds) {
        super("Подготовка к финалу", durationSeconds, true);
        this.game = game;
    }

    @Override
    public void onStart(Game g) {
        game.setPvpEnabled(true);
        game.setNetherAllowed(false);
        secondsInPhase = 0;
    }

    @Override
    public void onTick(Game g, int ticksRemaining) {
        if (ticksRemaining % 20 == 0) {
            secondsInPhase++;
            // Progressive toxicity for anyone still in the Nether!
            game.getArenaManager().tickNetherToxicity(secondsInPhase);
        }

        int secondsRemaining = ticksRemaining / 20;
        int minutes = secondsRemaining / 60;
        int seconds = secondsRemaining % 60;

        float progress = (float) ticksRemaining / getDurationTicks();
        game.getHudManager().updateBossBar(
                Text.literal(String.format("До Судной ночи: %02d:%02d", minutes, seconds)).formatted(Formatting.DARK_PURPLE, Formatting.BOLD),
                progress,
                BossBar.Color.PURPLE
        );

        if (ticksRemaining == 1200) { // 1 minute
            game.getHudManager().broadcast(Text.literal("\n§c§l[ТРЕВОГА] §4До Судной ночи осталась 1 минута! Респавны будут отключены, граница начнет сжатие!\n"));
            game.getHudManager().broadcastActionbar(Text.literal("⚠ До Судной ночи осталась 1 минута!").formatted(Formatting.RED, Formatting.BOLD));
            game.getHudManager().playSound(SoundEvents.ENTITY_WITHER_AMBIENT, SoundCategory.AMBIENT, 0.8f, 1.0f);
        } else if (ticksRemaining == 200) { // 10 seconds
            game.getHudManager().broadcastActionbar(Text.literal("⚠ Судная ночь через 10 секунд!").formatted(Formatting.RED, Formatting.BOLD));
            game.getHudManager().playSound(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), SoundCategory.MASTER, 1.0f, 0.5f);
        }
    }

    @Override
    public void onEnd(Game g) {
    }
}
