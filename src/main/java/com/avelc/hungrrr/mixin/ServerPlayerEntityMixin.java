package com.avelc.hungrrr.mixin;

import com.avelc.hungrrr.core.game.GameManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.TeleportTarget;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerEntityMixin {

    @Inject(method = "teleportTo", at = @At("HEAD"), cancellable = true)
    private void hungrrr$onTeleportTo(TeleportTarget target, CallbackInfoReturnable<ServerPlayerEntity> cir) {
        if (target != null && target.world().getRegistryKey() == World.NETHER) {
            ServerPlayerEntity self = (ServerPlayerEntity) (Object) this;
            GameManager gm = GameManager.getInstance();
            if (gm != null && gm.handlePlayerPortal(self)) {
                cir.setReturnValue(self);
            }
        }
    }
}
