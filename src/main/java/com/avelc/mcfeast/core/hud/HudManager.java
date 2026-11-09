package com.avelc.mcfeast.core.hud;

import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.network.packet.s2c.play.PlayerListHeaderS2CPacket;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class HudManager {
    private final MinecraftServer server;
    private final ServerBossBar gameBossBar;

    public HudManager(MinecraftServer server) {
        this.server = server;
        this.gameBossBar = new ServerBossBar(
                Text.literal("MCFeast MiniGames").formatted(Formatting.GOLD, Formatting.BOLD),
                BossBar.Color.YELLOW,
                BossBar.Style.PROGRESS
        );
        this.gameBossBar.setVisible(false);
    }

    public void showBossBar() {
        gameBossBar.setVisible(true);
        updateBossBarPlayers();
    }

    public void hideBossBar() {
        gameBossBar.setVisible(false);
        gameBossBar.clearPlayers();
    }

    public void updateBossBar(Text title, float percent, BossBar.Color color) {
        gameBossBar.setName(title);
        gameBossBar.setPercent(Math.max(0.0f, Math.min(1.0f, percent)));
        gameBossBar.setColor(color);
        updateBossBarPlayers();
    }

    public void updateBossBarPlayers() {
        if (!gameBossBar.isVisible() || server == null) return;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (!gameBossBar.getPlayers().contains(player)) {
                gameBossBar.addPlayer(player);
            }
        }
    }

    public void removePlayerFromBossBar(ServerPlayerEntity player) {
        gameBossBar.removePlayer(player);
    }

    public void sendTitle(ServerPlayerEntity player, Text title, Text subtitle, int fadeInTicks, int stayTicks, int fadeOutTicks) {
        player.networkHandler.sendPacket(new TitleFadeS2CPacket(fadeInTicks, stayTicks, fadeOutTicks));
        if (title != null) {
            player.networkHandler.sendPacket(new TitleS2CPacket(title));
        }
        if (subtitle != null) {
            player.networkHandler.sendPacket(new SubtitleS2CPacket(subtitle));
        }
    }

    public void broadcastTitle(Text title, Text subtitle, int fadeInTicks, int stayTicks, int fadeOutTicks) {
        if (server == null) return;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            sendTitle(player, title, subtitle, fadeInTicks, stayTicks, fadeOutTicks);
        }
    }

    public void broadcastActionbar(Text message) {
        if (server == null) return;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            player.sendMessage(message, true);
        }
    }

    public void broadcast(Text message) {
        if (server == null) return;
        server.getPlayerManager().broadcast(message, false);
    }

    public void updateTabList(Text header, Text footer) {
        if (server == null) return;
        PlayerListHeaderS2CPacket packet = new PlayerListHeaderS2CPacket(header, footer);
        server.getPlayerManager().sendToAll(packet);
    }

    public void playSound(SoundEvent sound, SoundCategory category, float volume, float pitch) {
        if (server == null) return;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            player.playSoundToPlayer(sound, category, volume, pitch);
        }
    }

    public void playSoundToPlayer(ServerPlayerEntity player, SoundEvent sound, SoundCategory category, float volume, float pitch) {
        player.playSoundToPlayer(sound, category, volume, pitch);
    }
}
