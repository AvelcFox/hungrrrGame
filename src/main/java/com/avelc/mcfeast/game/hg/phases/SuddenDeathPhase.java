package com.avelc.mcfeast.game.hg.phases;

import com.avelc.mcfeast.core.game.Game;
import com.avelc.mcfeast.core.phase.TimedPhase;
import com.avelc.mcfeast.game.hg.HungerGamesGame;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class SuddenDeathPhase extends TimedPhase {
    private final HungerGamesGame game;

    public SuddenDeathPhase(HungerGamesGame game) {
        super("Судная ночь", -1, false);
        this.game = game;
    }

    @Override
    public void onStart(Game g) {
        game.setPvpEnabled(true);
        game.setNetherAllowed(false);
        game.setRespawnAllowed(false);

        game.getLeaderMechanic().clearAllRespawns();

        game.getArenaManager().shrinkBorder(
                game.getConfig().endSize,
                game.getConfig().shrinkTimeSeconds
        );

        game.getHudManager().broadcast(Text.literal("\n§c§lСУДНАЯ НОЧЬ! §4РЕСПАВН ОТКЛЮЧЕН! §cБАРЬЕР ЕДЕТ!\n"));
        game.getHudManager().broadcastActionbar(Text.literal("⚔ СУДНАЯ НОЧЬ! Респавны отключены, граница сжимается!").formatted(Formatting.DARK_RED, Formatting.BOLD));
        game.getHudManager().playSound(SoundEvents.ENTITY_WITHER_DEATH, SoundCategory.AMBIENT, 1.0f, 0.7f);
    }

    @Override
    public void onTick(Game g, int ticksRemaining) {
        // Continue ticking nether toxicity if anyone is somehow still in the Nether
        game.getArenaManager().tickNetherToxicity(120);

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
