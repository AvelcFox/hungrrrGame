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

        game.getHudManager().broadcast(Text.literal("\n§4§l🔥 АД ОТКРЫЛСЯ! §7Порталы разблокированы, вход разрешен.\n"));
        game.getHudManager().broadcastActionbar(Text.literal("🔥 АД ОТКРЫЛСЯ! Порталы разблокированы.").formatted(Formatting.DARK_RED, Formatting.BOLD));
        game.getHudManager().playSound(SoundEvents.BLOCK_PORTAL_TRAVEL, SoundCategory.AMBIENT, 0.9f, 0.9f);
    }

    @Override
    public void onTick(Game g, int ticksRemaining) {
        int secondsRemaining = ticksRemaining / 20;
        int minutes = secondsRemaining / 60;
        int seconds = secondsRemaining % 60;

        float progress = (float) ticksRemaining / getDurationTicks();
        game.getHudManager().updateBossBar(
                Text.literal(String.format("До закрытия входа в Ад: %02d:%02d", minutes, seconds)).formatted(Formatting.DARK_RED, Formatting.BOLD),
                progress,
                BossBar.Color.RED
        );

        // Advance warnings before Nether entrance closes (No intrusive titles!)
        if (ticksRemaining == 6000) { // 5 minutes
            game.getHudManager().broadcast(Text.literal("\n§c§l[ВНИМАНИЕ] §eДо закрытия входа в Ад осталось §c5 минут§e! Планируйте выход!\n"));
            game.getHudManager().playSound(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), SoundCategory.MASTER, 1.0f, 1.0f);
        } else if (ticksRemaining == 2400) { // 2 minutes
            game.getHudManager().broadcast(Text.literal("§c§l[ВНИМАНИЕ] §eДо закрытия входа в Ад осталось §c2 минуты§e!"));
        } else if (ticksRemaining == 1200) { // 1 minute
            game.getHudManager().broadcast(Text.literal("\n§4§l[ТРЕВОГА] §cВнимание: Через 1 минуту вход в Ад закроется! Начнется токсичное заражение!\n"));
            game.getHudManager().broadcastActionbar(Text.literal("⚠ Через 1 минуту вход в Ад закроется! Выход останется открыт.").formatted(Formatting.RED, Formatting.BOLD));
            game.getHudManager().playSound(SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.MASTER, 0.7f, 1.2f);
        } else if (ticksRemaining == 600) { // 30 seconds
            game.getHudManager().broadcast(Text.literal("§4§l⚠ Вход в Ад закроется через 30 секунд! Выход в Верхний мир останется открыт!"));
            game.getHudManager().broadcastActionbar(Text.literal("⚠ Вход в Ад закроется через 30с! Выход остается открыт.").formatted(Formatting.GOLD, Formatting.BOLD));
            game.getHudManager().playSound(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), SoundCategory.MASTER, 1.0f, 1.8f);
        } else if (ticksRemaining == 200) { // 10 seconds
            game.getHudManager().broadcastActionbar(Text.literal("⚠ Вход в Ад закроется через 10 секунд!").formatted(Formatting.RED, Formatting.BOLD));
            game.getHudManager().playSound(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), SoundCategory.MASTER, 1.0f, 1.9f);
        } else if (ticksRemaining <= 100 && ticksRemaining % 20 == 0 && ticksRemaining > 0) { // 5..1 seconds
            int sec = ticksRemaining / 20;
            game.getHudManager().broadcastActionbar(Text.literal(String.format("⚠ Закрытие входа в Ад через: %d...", sec)).formatted(Formatting.RED, Formatting.BOLD));
            game.getHudManager().playSound(SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.MASTER, 1.5f, 1.0f);
        }
    }

    @Override
    public void onEnd(Game g) {
        game.setNetherAllowed(false);

        game.getHudManager().broadcast(Text.literal("\n§4§lВХОД В АД ЗАКРЫТ! §cПорталы из Верхнего мира отключены.\n" +
                "§eВыход из Ада по-прежнему РАБОТАЕТ! В Аду нарастает токсичный воздух — бегите к порталам выхода!\n"));
        game.getHudManager().broadcastActionbar(Text.literal("☣ ВХОД В АД ЗАКРЫТ! Выход открыт, в Аду нарастает яд!").formatted(Formatting.DARK_RED, Formatting.BOLD));
        game.getHudManager().playSound(SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 1.0f, 0.7f);
    }
}
