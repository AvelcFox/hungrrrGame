package com.avelc.mcfeast.game.hg.mechanics;

import com.avelc.mcfeast.game.hg.HungerGamesGame;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class NetherPortalBlocker {
    private final HungerGamesGame game;

    public NetherPortalBlocker(HungerGamesGame game) {
        this.game = game;
    }

    public boolean handlePortal(ServerPlayerEntity player) {
        if (game.isRunning() && !game.isNetherAllowed()) {
            player.sendMessage(Text.literal("⛔ ВХОД В АД ЗАКРЫТ! Порталы из Верхнего мира больше не работают.").formatted(Formatting.RED, Formatting.BOLD), true);
            game.getHudManager().playSoundToPlayer(player, SoundEvents.BLOCK_CHEST_LOCKED, SoundCategory.PLAYERS, 1.0f, 0.8f);
            return true;
        }
        return false;
    }
}
