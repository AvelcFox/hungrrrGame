package com.avelc.mcfeast.mixin;

import com.avelc.mcfeast.game.hg.spectator.SpectatorManager;
import com.avelc.mcfeast.lobby.LobbyGuiManager;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {

    @Inject(method = "dropItem(Lnet/minecraft/item/ItemStack;ZZ)Lnet/minecraft/entity/ItemEntity;", at = @At("HEAD"), cancellable = true)
    private void mcfeast$preventDropLobbyItem(ItemStack stack, boolean throwRandomly, boolean retainOwnership, CallbackInfoReturnable<ItemEntity> cir) {
        if (stack != null && (LobbyGuiManager.isLobbyItem(stack) || SpectatorManager.isSpectatorItem(stack))) {
            cir.setReturnValue(null);
        }
    }
}
