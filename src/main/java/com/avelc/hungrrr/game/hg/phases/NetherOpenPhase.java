package com.avelc.hungrrr.game.hg.phases;

import com.avelc.hungrrr.core.game.Game;
import com.avelc.hungrrr.core.phase.TimedPhase;
import com.avelc.hungrrr.game.hg.HungerGamesGame;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class NetherOpenPhase extends TimedPhase {
    private final HungerGamesGame game;

    public NetherOpenPhase(HungerGamesGame game, int durationSeconds) {
        super("Нижний мир открыт", durationSeconds, true);
        this.game = game;
    }

    @Override
    public void onStart(Game g) {
        game.setPvpEnabled(true);
        game.setNetherAllowed(true);

        // Adjust world border for nether opening if specified
        game.getArenaManager().configureBorder(
                game.getConfig().centerX,
                game.getConfig().centerZ,
                game.getConfig().adOpenSize
        );

        game.getHudManager().broadcast(Text.literal("\n§4§lАД ОТКРЫЛСЯ! §7Можно активировать порталы.\n"));
        game.getHudManager().broadcastTitle(
                Text.literal("АД ОТКРЫТ").formatted(Formatting.DARK_RED, Formatting.BOLD),
                Text.literal("Порталы разблокированы!").formatted(Formatting.GOLD),
                10, 40, 10
        );
        game.getHudManager().playSound(SoundEvents.BLOCK_PORTAL_TRAVEL, SoundCategory.AMBIENT, 0.9f, 0.9f);
    }

    @Override
    public void onTick(Game g, int ticksRemaining) {
        int secondsRemaining = ticksRemaining / 20;
        int minutes = secondsRemaining / 60;
        int seconds = secondsRemaining % 60;

        float progress = (float) ticksRemaining / getDurationTicks();
        game.getHudManager().updateBossBar(
                Text.literal(String.format("До закрытия Ада: %02d:%02d", minutes, seconds)).formatted(Formatting.DARK_RED, Formatting.BOLD),
                progress,
                BossBar.Color.RED
        );
    }

    @Override
    public void onEnd(Game g) {
        game.setNetherAllowed(false);
        game.getHudManager().broadcast(Text.literal("\n§4§lАД ЗАКРЫТ! §cВсе игроки внутри погибли.\n"));
        game.getHudManager().broadcastTitle(
                Text.literal("АД ЗАКРЫТ").formatted(Formatting.DARK_RED, Formatting.BOLD),
                Text.literal("Оставшиеся в аду погибли").formatted(Formatting.RED),
                10, 40, 10
        );
        game.getArenaManager().purgeNetherPlayers();
    }
}
