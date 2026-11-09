package com.avelc.hungrrr.game.hg.mechanics;

import com.avelc.hungrrr.core.team.GameTeam;
import com.avelc.hungrrr.game.hg.HungerGamesGame;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LodestoneTrackerComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.GlobalPos;

import java.util.Optional;

public class CompassTracker {
    private final HungerGamesGame game;

    public CompassTracker(HungerGamesGame game) {
        this.game = game;
    }

    public boolean handleUseItem(ServerPlayerEntity player, ItemStack stack, Hand hand) {
        if (!stack.isOf(Items.COMPASS)) return false;
        if (!game.isRunning()) return false;

        GameTeam team = game.getTeamManager().getPlayerTeam(player);
        if (team == null) return false;

        if (team.hasLeader()) {
            ServerPlayerEntity leader = game.getServer().getPlayerManager().getPlayer(team.getLeaderUuid());
            if (leader != null && !leader.isSpectator()) {
                BlockPos targetPos = leader.getBlockPos();
                updateCompassTarget(stack, leader.getServerWorld().getRegistryKey(), targetPos);
                player.sendMessage(Text.literal("✦ Компас указывает на лидера: ").formatted(Formatting.GREEN)
                        .append(Text.literal(leader.getName().getString()).formatted(Formatting.YELLOW, Formatting.BOLD)), true);
                return true;
            }
        }

        // Leader is dead or not found -> point to arena center
        int cx = (int) game.getConfig().centerX;
        int cz = (int) game.getConfig().centerZ;
        BlockPos centerPos = new BlockPos(cx, 64, cz);
        updateCompassTarget(stack, player.getServerWorld().getRegistryKey(), centerPos);
        player.sendMessage(Text.literal("⚠ Лидер мертв! Компас указывает на центр арены [0, 0].").formatted(Formatting.RED), true);
        return true;
    }

    private void updateCompassTarget(ItemStack stack, net.minecraft.registry.RegistryKey<net.minecraft.world.World> worldKey, BlockPos pos) {
        try {
            GlobalPos globalPos = GlobalPos.create(worldKey, pos);
            LodestoneTrackerComponent tracker = new LodestoneTrackerComponent(Optional.of(globalPos), false);
            stack.set(DataComponentTypes.LODESTONE_TRACKER, tracker);
        } catch (Throwable ignored) {
            // Fallback gracefully if components differ
        }
    }
}
