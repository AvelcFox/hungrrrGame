package com.avelc.mcfeast.mixin;

import com.avelc.mcfeast.core.game.GameManager;
import com.avelc.mcfeast.game.hg.HungerGamesGame;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.TeleportTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerEntityMixin {

    @Inject(method = "teleportTo", at = @At("HEAD"), cancellable = true)
    private void mcfeast$onTeleportTo(TeleportTarget target, CallbackInfoReturnable<ServerPlayerEntity> cir) {
        if (target == null) return;

        ServerPlayerEntity self = (ServerPlayerEntity) (Object) this;
        GameManager gm = GameManager.getInstance();
        if (gm == null) return;

        if (gm.getActiveGame() instanceof HungerGamesGame hg) {
            ServerWorld targetWorld = target.world();
            boolean isLobby = hg.getArenaManager().isLobbyWorld(targetWorld);

            // 1. Without active game, completely forbid non-admins from leaving the Lobby dimension
            if (!hg.isRunning() && !isLobby && !self.hasPermissionLevel(2) && !self.isCreative()) {
                self.sendMessage(Text.literal("⛔ Доступ в другие миры заблокирован! Игра не запущена.")
                        .formatted(Formatting.RED, Formatting.BOLD), true);
                self.playSoundToPlayer(SoundEvents.BLOCK_CHEST_LOCKED, SoundCategory.PLAYERS, 1.0f, 0.8f);
                cir.setReturnValue(self);
                return;
            }

            // 2. When game is active, check Nether portal access
            if (hg.isRunning() && hg.getArenaManager().isNetherWorld(targetWorld)) {
                if (gm.handlePlayerPortal(self)) {
                    cir.setReturnValue(self);
                    return;
                }
            }

            // 3. When successfully escaping from Nether back to the Overworld arena
            if (hg.isRunning() && hg.getArenaManager().isNetherWorld(self.getServerWorld()) && hg.getArenaManager().isGameWorld(targetWorld)) {
                self.removeStatusEffect(net.minecraft.entity.effect.StatusEffects.POISON);
                self.removeStatusEffect(net.minecraft.entity.effect.StatusEffects.WITHER);
                self.removeStatusEffect(net.minecraft.entity.effect.StatusEffects.SLOWNESS);
                self.sendMessage(Text.literal("✦ Вы успели выбраться из Ада в Верхний мир!").formatted(Formatting.GREEN, Formatting.BOLD), true);
                self.playSoundToPlayer(SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 1.0f, 1.2f);
            }
        }
    }
}
