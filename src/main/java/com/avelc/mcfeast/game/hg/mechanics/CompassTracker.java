package com.avelc.mcfeast.game.hg.mechanics;

import com.avelc.mcfeast.core.team.GameTeam;
import com.avelc.mcfeast.game.hg.HungerGamesGame;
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
                int dist = (int) Math.sqrt(player.squaredDistanceTo(leader));
                int hp = (int) leader.getHealth();
                player.sendMessage(Text.literal("✦ Компас -> Лидер: ").formatted(Formatting.GREEN)
                        .append(Text.literal(leader.getName().getString()).formatted(Formatting.YELLOW, Formatting.BOLD))
                        .append(Text.literal(String.format(" [%dм | %d HP]", dist, hp)).formatted(Formatting.AQUA)), true);
                return true;
            }
        }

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
        }
    }
}
