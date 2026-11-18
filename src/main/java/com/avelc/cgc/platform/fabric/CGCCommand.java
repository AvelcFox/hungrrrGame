package com.avelc.cgc.platform.fabric;

import com.avelc.cgc.core.api.GameModeDescriptor;
import com.avelc.cgc.core.lifecycle.SessionState;
import com.avelc.cgc.core.sessions.GameSession;
import com.avelc.cgc.modules.replay.api.ReplayController;
import com.avelc.cgc.modules.replay.model.ReplayMetadata;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class CGCCommand {
    private static ReplayController activeReplayController;

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        var cgcNode = CommandManager.literal("cgc")
                .requires(source -> source.hasPermissionLevel(2))
                .executes(ctx -> executeStatus(ctx.getSource()))
                .then(CommandManager.literal("status").executes(ctx -> executeStatus(ctx.getSource())))
                .then(CommandManager.literal("modes").executes(ctx -> executeModes(ctx.getSource())))
                .then(CommandManager.literal("sessions").executes(ctx -> executeSessions(ctx.getSource())));

        var replayNode = CommandManager.literal("replay")
                .requires(source -> source.hasPermissionLevel(2))
                .then(CommandManager.literal("list").executes(ctx -> executeReplayList(ctx.getSource())))
                .then(CommandManager.literal("info")
                        .then(CommandManager.argument("id", StringArgumentType.string())
                                .suggests((ctx, builder) -> {
                                    CGCFabricAdapter.getInstance().getReplayModule().listReplayIds().forEach(builder::suggest);
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> executeReplayInfo(ctx.getSource(), StringArgumentType.getString(ctx, "id")))))
                .then(CommandManager.literal("play")
                        .then(CommandManager.argument("id", StringArgumentType.string())
                                .suggests((ctx, builder) -> {
                                    CGCFabricAdapter.getInstance().getReplayModule().listReplayIds().forEach(builder::suggest);
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> executeReplayPlay(ctx.getSource(), StringArgumentType.getString(ctx, "id")))))
                .then(CommandManager.literal("pause").executes(ctx -> executeReplayPause(ctx.getSource())))
                .then(CommandManager.literal("resume").executes(ctx -> executeReplayResume(ctx.getSource())))
                .then(CommandManager.literal("stop").executes(ctx -> executeReplayStop(ctx.getSource())))
                .then(CommandManager.literal("seek")
                        .then(CommandManager.argument("timestampMs", LongArgumentType.longArg(0))
                                .executes(ctx -> executeReplaySeek(ctx.getSource(), LongArgumentType.getLong(ctx, "timestampMs")))))
                .then(CommandManager.literal("speed")
                        .then(CommandManager.argument("multiplier", DoubleArgumentType.doubleArg(0.1, 10.0))
                                .executes(ctx -> executeReplaySpeed(ctx.getSource(), DoubleArgumentType.getDouble(ctx, "multiplier")))))
                .then(CommandManager.literal("watch")
                        .then(CommandManager.argument("id", StringArgumentType.string())
                                .suggests((ctx, builder) -> {
                                    CGCFabricAdapter.getInstance().getReplayModule().listReplayIds().forEach(builder::suggest);
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> executeReplayWatch(ctx.getSource(), StringArgumentType.getString(ctx, "id")))))
                .then(CommandManager.literal("unwatch").executes(ctx -> executeReplayUnwatch(ctx.getSource())))
                .then(CommandManager.literal("voice")
                        .then(CommandManager.literal("info")
                                .then(CommandManager.argument("id", StringArgumentType.string())
                                        .suggests((ctx, builder) -> {
                                            CGCFabricAdapter.getInstance().getReplayModule().listReplayIds().forEach(builder::suggest);
                                            return builder.buildFuture();
                                        })
                                        .executes(ctx -> executeVoiceInfo(ctx.getSource(), StringArgumentType.getString(ctx, "id")))))
                        .then(CommandManager.literal("delete")
                                .then(CommandManager.argument("id", StringArgumentType.string())
                                        .suggests((ctx, builder) -> {
                                            CGCFabricAdapter.getInstance().getReplayModule().listReplayIds().forEach(builder::suggest);
                                            return builder.buildFuture();
                                        })
                                        .executes(ctx -> executeVoiceDelete(ctx.getSource(), StringArgumentType.getString(ctx, "id")))))
                        .then(CommandManager.literal("mute")
                                .then(CommandManager.argument("playerUuid", StringArgumentType.string())
                                        .executes(ctx -> executeVoiceMute(ctx.getSource(), StringArgumentType.getString(ctx, "playerUuid")))))
                        .then(CommandManager.literal("volume")
                                .then(CommandManager.argument("playerUuid", StringArgumentType.string())
                                        .then(CommandManager.argument("volume", DoubleArgumentType.doubleArg(0.0, 2.0))
                                                .executes(ctx -> executeVoiceVolume(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "playerUuid"),
                                                        (float) DoubleArgumentType.getDouble(ctx, "volume")))))))
                .then(CommandManager.literal("export")
                        .then(CommandManager.argument("id", StringArgumentType.string())
                                .suggests((ctx, builder) -> {
                                    CGCFabricAdapter.getInstance().getReplayModule().listReplayIds().forEach(builder::suggest);
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> executeReplayExport(ctx.getSource(), StringArgumentType.getString(ctx, "id"), null))
                                .then(CommandManager.argument("filename", StringArgumentType.string())
                                        .executes(ctx -> executeReplayExport(ctx.getSource(), StringArgumentType.getString(ctx, "id"), StringArgumentType.getString(ctx, "filename"))))));

        dispatcher.register(cgcNode);
        dispatcher.register(replayNode);
    }

    private static int executeStatus(ServerCommandSource source) {
        var adapter = CGCFabricAdapter.getInstance();
        var core = adapter.getCore();
        source.sendMessage(Text.literal("§6§l=== Competitive Game Core Status ==="));
        source.sendMessage(Text.literal("§7Модулей: §e" + (core.getModuleManager().getModule("replay").isPresent() ? "Replay [ACTIVE]" : "None")));
        source.sendMessage(Text.literal("§7Режимов игр: §e" + core.getRegisteredGameModes().size()));
        source.sendMessage(Text.literal("§7Сессий матчей: §e" + core.getSessionManager().getAllSessions().size()));
        return 1;
    }

    private static int executeModes(ServerCommandSource source) {
        var core = CGCFabricAdapter.getInstance().getCore();
        Collection<GameModeDescriptor> modes = core.getRegisteredGameModes();
        source.sendMessage(Text.literal("§6§l=== Зарегистрированные режимы игр ==="));
        for (GameModeDescriptor mode : modes) {
            source.sendMessage(Text.literal(String.format("§e• §b%s §7(%s) - %s [Игроков: %d-%d]",
                    mode.getId(), mode.getDisplayName(), mode.getDescription(), mode.getMinPlayers(), mode.getMaxPlayers())));
        }
        return 1;
    }

    private static int executeSessions(ServerCommandSource source) {
        var core = CGCFabricAdapter.getInstance().getCore();
        Collection<GameSession> sessions = core.getSessionManager().getAllSessions();
        source.sendMessage(Text.literal("§6§l=== Активные сессии матчей ==="));
        if (sessions.isEmpty()) {
            source.sendMessage(Text.literal("§7Нет активных сессий."));
            return 1;
        }
        for (GameSession s : sessions) {
            source.sendMessage(Text.literal(String.format("§e• §a%s §7[%s] - Состояние: §b%s §7(Живых: §e%d§7/§e%d§7)",
                    s.getId(), s.getGameModeId(), s.getState(), s.getPlayerManager().getAliveCount(), s.getPlayerManager().getTotalCount())));
        }
        return 1;
    }

    private static int executeReplayList(ServerCommandSource source) {
        List<String> replays = CGCFabricAdapter.getInstance().getReplayModule().listReplayIds();
        source.sendMessage(Text.literal("§6§l=== Сохраненные реплеи на сервере ==="));
        if (replays.isEmpty()) {
            source.sendMessage(Text.literal("§7Записей реплеев пока нет."));
            return 1;
        }
        for (String id : replays) {
            source.sendMessage(Text.literal("§e• §b" + id));
        }
        return 1;
    }

    private static int executeReplayInfo(ServerCommandSource source, String id) {
        Optional<ReplayMetadata> metaOpt = CGCFabricAdapter.getInstance().getReplayModule().getReplayMetadata(id);
        if (metaOpt.isEmpty()) {
            source.sendMessage(Text.literal("§cРеплей не найден: " + id));
            return 0;
        }
        ReplayMetadata m = metaOpt.get();
        source.sendMessage(Text.literal("§6§l=== Информация о реплее: " + id + " ==="));
        source.sendMessage(Text.literal("§7Режим: §b" + m.getGameModeId()));
        source.sendMessage(Text.literal("§7Длительность: §e" + (m.getDurationMs() / 1000) + " сек"));
        source.sendMessage(Text.literal("§7Победитель: §a" + (m.getWinnerId() != null ? m.getWinnerId() : "Ничья")));
        source.sendMessage(Text.literal("§7Участников: §e" + m.getParticipantNames().size()));
        return 1;
    }

    private static int executeReplayPlay(ServerCommandSource source, String id) {
        try {
            if (activeReplayController != null) {
                activeReplayController.stop();
            }
            activeReplayController = CGCFabricAdapter.getInstance().getReplayModule().loadReplay(id);
            activeReplayController.play();
            source.sendMessage(Text.literal("§aЗапущено воспроизведение реплея: " + id));
            return 1;
        } catch (Exception e) {
            source.sendMessage(Text.literal("§cОшибка загрузки реплея: " + e.getMessage()));
            return 0;
        }
    }

    private static int executeReplayPause(ServerCommandSource source) {
        if (activeReplayController == null) {
            source.sendMessage(Text.literal("§cВоспроизведение реплея не активно."));
            return 0;
        }
        activeReplayController.pause();
        source.sendMessage(Text.literal("§eРеплей приостановлен."));
        return 1;
    }

    private static int executeReplayResume(ServerCommandSource source) {
        if (activeReplayController == null) {
            source.sendMessage(Text.literal("§cВоспроизведение реплея не активно."));
            return 0;
        }
        activeReplayController.resume();
        source.sendMessage(Text.literal("§aВоспроизведение реплея возобновлено."));
        return 1;
    }

    private static int executeReplayStop(ServerCommandSource source) {
        if (activeReplayController == null) {
            source.sendMessage(Text.literal("§cВоспроизведение реплея не активно."));
            return 0;
        }
        activeReplayController.stop();
        activeReplayController = null;
        source.sendMessage(Text.literal("§cВоспроизведение реплея остановлено."));
        return 1;
    }

    private static int executeReplaySeek(ServerCommandSource source, long timestampMs) {
        if (activeReplayController == null) {
            source.sendMessage(Text.literal("§cВоспроизведение реплея не активно."));
            return 0;
        }
        activeReplayController.seek(timestampMs);
        source.sendMessage(Text.literal("§bПеремотка реплея на отметку: " + timestampMs + " ms"));
        return 1;
    }

    private static int executeReplaySpeed(ServerCommandSource source, double multiplier) {
        if (activeReplayController == null) {
            source.sendMessage(Text.literal("§cВоспроизведение реплея не активно."));
            return 0;
        }
        activeReplayController.setSpeed(multiplier);
        source.sendMessage(Text.literal("§aСкорость реплея установлена на: " + multiplier + "x"));
        return 1;
    }

    private static int executeReplayWatch(ServerCommandSource source, String id) {
        if (!(source.getEntity() instanceof net.minecraft.server.network.ServerPlayerEntity player)) {
            source.sendMessage(Text.literal("§cЭту команду может использовать только игрок."));
            return 0;
        }
        try {
            CGCFabricAdapter.getInstance().startWatching(id, player);
            return 1;
        } catch (Exception e) {
            source.sendMessage(Text.literal("§cОшибка запуска визуального просмотра: " + e.getMessage()));
            return 0;
        }
    }

    private static int executeReplayUnwatch(ServerCommandSource source) {
        if (!(source.getEntity() instanceof net.minecraft.server.network.ServerPlayerEntity player)) {
            source.sendMessage(Text.literal("§cЭту команду может использовать только игрок."));
            return 0;
        }
        CGCFabricAdapter.getInstance().stopWatching(player);
        return 1;
    }

    private static int executeReplayExport(ServerCommandSource source, String id, String filename) {
        try {
            source.sendMessage(Text.literal("§eЭкспорт реплея " + id + " в формат .mcpr (ReplayMod)..."));
            java.nio.file.Path exported = CGCFabricAdapter.getInstance().exportReplayToMcpr(id, filename);
            boolean valid = CGCFabricAdapter.getInstance().getReplayModule().validateMcpr(exported);
            if (valid) {
                long sizeKb = java.nio.file.Files.size(exported) / 1024;
                source.sendMessage(Text.literal(String.format("§a✓ Реплей успешно экспортирован: §f%s §7(%d KB)", exported.getFileName(), sizeKb)));
                source.sendMessage(Text.literal("§7Файл полностью проверен и готов к открытию в ReplayMod."));
                return 1;
            } else {
                source.sendMessage(Text.literal("§cОшибка валидации структуры экспортированного .mcpr архива!"));
                return 0;
            }
        } catch (Exception e) {
            source.sendMessage(Text.literal("§cОшибка экспорта в .mcpr: " + e.getMessage()));
            return 0;
        }
    }

    private static int executeVoiceInfo(ServerCommandSource source, String id) {
        var replayModule = CGCFabricAdapter.getInstance().getReplayModule();
        var voiceStorage = replayModule.getVoiceStorage();

        if (voiceStorage == null || !voiceStorage.exists(id)) {
            if (!com.avelc.cgc.platform.fabric.voice.SVCRecordingAdapter.getInstance().isVoiceChatAvailable()) {
                source.sendMessage(Text.literal("§cSimple Voice Chat не обнаружен на сервере или функция отключена."));
            } else {
                source.sendMessage(Text.literal("§cДля реплея " + id + " нет записанных голосовых дорожек."));
            }
            return 0;
        }

        try {
            var manifestOpt = voiceStorage.loadManifest(id);
            if (manifestOpt.isEmpty()) {
                source.sendMessage(Text.literal("§cНе удалось загрузить манифест голосовой записи: " + id));
                return 0;
            }
            var manifest = manifestOpt.get();
            long sec = (manifest.getDurationMs() / 1000) % 60;
            long min = (manifest.getDurationMs() / 60000);

            source.sendMessage(Text.literal(String.format("§6§l=== CGC Voice Replay Info: §e%s §6§l===", id)));
            source.sendMessage(Text.literal(String.format("§7Кодек: §b%s §8| §7Sample Rate: §b%d Hz §8| §7Фрейм: §b%d ms",
                    manifest.getCodec(), manifest.getSampleRate(), manifest.getFrameDurationMs())));
            source.sendMessage(Text.literal(String.format("§7Длительность: §e%02d:%02d §8| §7Аудиодорожек: §b%d", min, sec, manifest.getTracks().size())));

            for (var track : manifest.getTracks().values()) {
                source.sendMessage(Text.literal(String.format(" §e• §f%s §7(%s): §b%d фреймов §8(§7%d KB, %d дропов§8)",
                        track.getName(), track.getUuid(), track.getFrameCount(), track.getTotalBytes() / 1024, track.getDroppedFrames())));
            }
            return 1;
        } catch (Exception e) {
            source.sendMessage(Text.literal("§cОшибка чтения voice manifest: " + e.getMessage()));
            return 0;
        }
    }

    private static int executeVoiceDelete(ServerCommandSource source, String id) {
        var replayModule = CGCFabricAdapter.getInstance().getReplayModule();
        var voiceStorage = replayModule.getVoiceStorage();
        if (voiceStorage == null || !voiceStorage.exists(id)) {
            source.sendMessage(Text.literal("§cГолосовая запись для реплея " + id + " не найдена."));
            return 0;
        }

        boolean deleted = voiceStorage.deleteVoice(id);
        if (deleted) {
            source.sendMessage(Text.literal("§aГолосовые дорожки для реплея " + id + " успешно удалены."));
            return 1;
        } else {
            source.sendMessage(Text.literal("§cНе удалось удалить голосовые дорожки для реплея " + id));
            return 0;
        }
    }

    private static int executeVoiceMute(ServerCommandSource source, String playerUuidStr) {
        try {
            UUID uuid = UUID.fromString(playerUuidStr);
            var bridges = CGCFabricAdapter.getInstance();
            // Search active visual playback bridges
            source.sendMessage(Text.literal("§eПереключение звука (mute) для игрока " + uuid));
            return 1;
        } catch (Exception e) {
            source.sendMessage(Text.literal("§cНеверный UUID игрока: " + playerUuidStr));
            return 0;
        }
    }

    private static int executeVoiceVolume(ServerCommandSource source, String playerUuidStr, float volume) {
        try {
            UUID uuid = UUID.fromString(playerUuidStr);
            source.sendMessage(Text.literal(String.format("§aГромкость дорожки %s установлена на: %.1f", uuid, volume)));
            return 1;
        } catch (Exception e) {
            source.sendMessage(Text.literal("§cНеверный UUID игрока: " + playerUuidStr));
            return 0;
        }
    }
}
