package com.avelc.hungrrr.game.hg.phases;

import com.avelc.hungrrr.core.game.Game;
import com.avelc.hungrrr.core.phase.TimedPhase;
import com.avelc.hungrrr.game.hg.HungerGamesGame;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.GameRules;

public class GracePhase extends TimedPhase {
    private final HungerGamesGame game;

    public GracePhase(HungerGamesGame game, int durationSeconds) {
        super("Развитие (Мирное время)", durationSeconds, true);
        this.game = game;
    }

    @Override
    public void onStart(Game g) {
        game.setPvpEnabled(false);
        game.setNetherAllowed(false);
        game.getServer().getGameRules().get(GameRules.KEEP_INVENTORY).set(true, game.getServer());
    }

    @Override
    public void onTick(Game g, int ticksRemaining) {
        int secondsRemaining = ticksRemaining / 20;
        int minutes = secondsRemaining / 60;
        int seconds = secondsRemaining % 60;

        float progress = (float) ticksRemaining / getDurationTicks();
        game.getHudManager().updateBossBar(
                Text.literal(String.format("Развитие: %02d:%02d (PvP OFF)", minutes, seconds)).formatted(Formatting.GREEN, Formatting.BOLD),
                progress,
                BossBar.Color.GREEN
        );
    }

    @Override
    public void onEnd(Game g) {
        game.setPvpEnabled(true);
        game.getServer().getGameRules().get(GameRules.KEEP_INVENTORY).set(false, game.getServer());

        game.getHudManager().broadcast(Text.literal("\n§c§lPvP ВКЛЮЧЕНО! KeepInventory ВЫКЛЮЧЕН!\n"));
        game.getHudManager().broadcastTitle(
                Text.literal("PvP ВКЛЮЧЕНО!").formatted(Formatting.RED, Formatting.BOLD),
                Text.literal("Вещи теперь выпадают при смерти!").formatted(Formatting.YELLOW),
                10, 40, 10
        );
        game.getHudManager().playSound(SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 0.8f, 1.2f);
    }
}
