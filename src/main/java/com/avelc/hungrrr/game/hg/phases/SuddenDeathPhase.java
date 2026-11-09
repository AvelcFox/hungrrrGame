package com.avelc.hungrrr.game.hg.phases;

import com.avelc.hungrrr.core.game.Game;
import com.avelc.hungrrr.core.phase.TimedPhase;
import com.avelc.hungrrr.game.hg.HungerGamesGame;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class SuddenDeathPhase extends TimedPhase {
    private final HungerGamesGame game;

    public SuddenDeathPhase(HungerGamesGame game) {
        super("Судная ночь", -1, false); // Indefinite until victory
        this.game = game;
    }

    @Override
    public void onStart(Game g) {
        game.setPvpEnabled(true);
        game.setNetherAllowed(false);
        game.setRespawnAllowed(false);

        // Cancel any pending respawns
        game.getLeaderMechanic().clearAllRespawns();

        // Shrink border
        game.getArenaManager().shrinkBorder(
                game.getConfig().endSize,
                game.getConfig().shrinkTimeSeconds
        );

        game.getHudManager().broadcast(Text.literal("\n§c§lСУДНАЯ НОЧЬ! §4РЕСПАВН ОТКЛЮЧЕН! §cБАРЬЕР ЕДЕТ!\n"));
        game.getHudManager().broadcastTitle(
                Text.literal("СУДНАЯ НОЧЬ!").formatted(Formatting.DARK_RED, Formatting.BOLD),
                Text.literal("Респавны отключены! Граница сжимается!").formatted(Formatting.RED),
                10, 60, 10
        );
        game.getHudManager().playSound(SoundEvents.ENTITY_WITHER_DEATH, SoundCategory.AMBIENT, 1.0f, 0.7f);
    }

    @Override
    public void onTick(Game g, int ticksRemaining) {
        game.getHudManager().updateBossBar(
                Text.literal("⚔ СУДНАЯ НОЧЬ: Сражение до последнего!").formatted(Formatting.DARK_RED, Formatting.BOLD),
                1.0f,
                BossBar.Color.PURPLE
        );
    }

    @Override
    public void onEnd(Game g) {
    }
}
