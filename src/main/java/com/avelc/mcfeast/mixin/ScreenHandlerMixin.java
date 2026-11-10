package com.avelc.mcfeast.mixin;

import com.avelc.mcfeast.game.hg.spectator.SpectatorManager;
import com.avelc.mcfeast.lobby.LobbyGuiManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.ScreenHandlerSlotUpdateS2CPacket;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenHandler.class)
public abstract class ScreenHandlerMixin {
    @Shadow
    public abstract Slot getSlot(int index);

    @Shadow
    public abstract ItemStack getCursorStack();

    @Inject(method = "onSlotClick", at = @At("HEAD"), cancellable = true)
    private void mcfeast$onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player, CallbackInfo ci) {
        if (!(player instanceof ServerPlayerEntity spe)) return;
        ScreenHandler handler = (ScreenHandler) (Object) this;

        // 1. Check cursor item
        ItemStack cursor = this.getCursorStack();
        if (cursor != null && !cursor.isEmpty()) {
            if (LobbyGuiManager.isLobbyItem(cursor) || SpectatorManager.isSpectatorItem(cursor)) {
                ci.cancel();
                spe.networkHandler.sendPacket(new ScreenHandlerSlotUpdateS2CPacket(
                        ScreenHandlerSlotUpdateS2CPacket.UPDATE_CURSOR_SYNC_ID, handler.nextRevision(), -1, ItemStack.EMPTY
                ));
                handler.syncState();
                spe.playerScreenHandler.syncState();
                if (LobbyGuiManager.isLobbyItem(cursor)) {
                    LobbyGuiManager.handleItemUse(spe, cursor);
                } else {
                    SpectatorManager.handleItemUse(spe, cursor);
                }
                return;
            }
        }

        // 2. Check hotbar swap (actionType == SWAP with number keys 1..9 or offhand)
        if (actionType == SlotActionType.SWAP && button >= 0 && button < 9) {
            ItemStack hotbarStack = spe.getInventory().getStack(button);
            if (LobbyGuiManager.isLobbyItem(hotbarStack) || SpectatorManager.isSpectatorItem(hotbarStack)) {
                ci.cancel();
                handler.syncState();
                spe.playerScreenHandler.syncState();
                return;
            }
        }

        // 3. Check clicked slot item
        if (slotIndex >= 0 && slotIndex < handler.slots.size()) {
            Slot slot = this.getSlot(slotIndex);
            if (slot != null && slot.hasStack()) {
                ItemStack stack = slot.getStack();
                if (LobbyGuiManager.isLobbyItem(stack)) {
                    ci.cancel();
                    handler.syncState();
                    spe.playerScreenHandler.syncState();
                    LobbyGuiManager.handleItemUse(spe, stack);
                } else if (SpectatorManager.isSpectatorItem(stack)) {
                    ci.cancel();
                    handler.syncState();
                    spe.playerScreenHandler.syncState();
                    SpectatorManager.handleItemUse(spe, stack);
                }
            }
        }
    }
}
