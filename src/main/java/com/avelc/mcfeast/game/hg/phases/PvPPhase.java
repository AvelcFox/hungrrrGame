package com.avelc.mcfeast.game.hg.phases;

import com.avelc.mcfeast.core.game.Game;
import com.avelc.mcfeast.core.phase.TimedPhase;
import com.avelc.mcfeast.game.hg.HungerGamesGame;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class PvPPhase extends TimedPhase {
    private final HungerGamesGame game;

    public PvPPhase(HungerGamesGame game, int durationSeconds) {
        super("PvP Сражение", durationSeconds, true);
        this.game = game;
    }

    @Override
    public void onStart(Game g) {
        game.setPvpEnabled(true);
        game.setNetherAllowed(false);
    }

    @Override
    public void onTick(Game g, int ticksRemaining) {
        int secondsRemaining = ticksRemaining / 20;
        int minutes = secondsRemaining / 60;
        int seconds = secondsRemaining % 60;

        float progress = (float) ticksRemaining / getDurationTicks();
        game.getHudManager().updateBossBar(
                Text.literal(String.format("До открытия Ада: %02d:%02d", minutes, seconds)).formatted(Formatting.GOLD, Formatting.BOLD),
                progress,
                BossBar.Color.YELLOW
        );

        // Advance warnings before Nether opens
        if (ticksRemaining == 1200) { // 60 seconds
            game.getHudManager().broadcast(Text.literal("§e⚠ До открытия Нижнего мира (Ада) осталась §61 минута§e!"));
            game.getHudManager().playSound(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), SoundCategory.MASTER, 1.0f, 1.2f);
        } else if (ticksRemaining == 600) { // 30 seconds
            game.getHudManager().broadcast(Text.literal("§e⚠ До открытия Нижнего мира осталось §630 секунд§e!"));
        } else if (ticksRemaining == 100) { // 5 seconds
            game.getHudManager().broadcastTitle(
                    Text.literal("АД ОТКРЫВАЕТСЯ...").formatted(Formatting.DARK_RED, Formatting.BOLD),
                    Text.literal("Приготовьте обсидиан и зажигалки!").formatted(Formatting.GOLD),
                    5, 30, 5
            );
            game.getHudManager().playSound(SoundEvents.BLOCK_PORTAL_TRIGGER, SoundCategory.AMBIENT, 0.8f, 1.0f);
        }
    }

    @Override
    public void onEnd(Game g) {
    }
}
