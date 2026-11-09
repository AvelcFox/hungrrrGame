package com.avelc.mcfeast.game.hg.phases;

import com.avelc.mcfeast.core.game.Game;
import com.avelc.mcfeast.core.phase.TimedPhase;
import com.avelc.mcfeast.game.hg.HungerGamesGame;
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

        // Advance warnings before Nether closes
        if (ticksRemaining == 6000) { // 5 minutes
            game.getHudManager().broadcast(Text.literal("\n§c§l[ВНИМАНИЕ] §eДо закрытия Нижнего мира осталось §c5 минут§e! Планируйте выход!\n"));
            game.getHudManager().playSound(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), SoundCategory.MASTER, 1.0f, 1.0f);
        } else if (ticksRemaining == 2400) { // 2 minutes
            game.getHudManager().broadcast(Text.literal("\n§c§l[ВНИМАНИЕ] §eДо закрытия Нижнего мира осталось §c2 минуты§e!\n"));
        } else if (ticksRemaining == 1200) { // 1 minute
            game.getHudManager().broadcast(Text.literal("\n§4§l[ТРЕВОГА] §cДо закрытия Ада осталась 1 минута! Все, кто останутся внутри, погибнут!\n"));
            game.getHudManager().broadcastTitle(
                    Text.literal("1 МИНУТА").formatted(Formatting.DARK_RED, Formatting.BOLD),
                    Text.literal("Покиньте Нижний мир немедленно!").formatted(Formatting.RED),
                    5, 40, 10
            );
            game.getHudManager().playSound(SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.MASTER, 0.7f, 1.2f);
        } else if (ticksRemaining == 600) { // 30 seconds
            game.getHudManager().broadcast(Text.literal("§4§l⚠ Закрытие Ада через 30 секунд! Выходите в порталы!"));
            game.getHudManager().playSound(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), SoundCategory.MASTER, 1.0f, 1.8f);
        } else if (ticksRemaining == 200) { // 10 seconds
            game.getHudManager().broadcast(Text.literal("§4§l⚠ Закрытие Ада через 10 секунд!"));
            game.getHudManager().playSound(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), SoundCategory.MASTER, 1.0f, 1.9f);
        } else if (ticksRemaining == 100) { // 5 seconds
            playCountdown(5);
        } else if (ticksRemaining == 80) { // 4 seconds
            playCountdown(4);
        } else if (ticksRemaining == 60) { // 3 seconds
            playCountdown(3);
        } else if (ticksRemaining == 40) { // 2 seconds
            playCountdown(2);
        } else if (ticksRemaining == 20) { // 1 second
            playCountdown(1);
        }
    }

    private void playCountdown(int seconds) {
        game.getHudManager().broadcastTitle(
                Text.literal(String.valueOf(seconds)).formatted(Formatting.DARK_RED, Formatting.BOLD),
                Text.literal("Закрытие Ада...").formatted(Formatting.RED),
                0, 20, 5
        );
        game.getHudManager().playSound(SoundEvents.UI_BUTTON_CLICK, SoundCategory.MASTER, 2.0f, 0.8f);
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
