package com.avelc.mcfeast.command;

import com.avelc.mcfeast.config.ConfigManager;
import com.avelc.mcfeast.config.HungerGamesConfig;
import com.avelc.mcfeast.core.arena.SpawnPoint;
import com.avelc.mcfeast.core.game.GameManager;
import com.avelc.mcfeast.core.team.GameTeam;
import com.avelc.mcfeast.game.hg.HungerGamesGame;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class HungerGamesCommand {

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        var hgCommand = CommandManager.literal("hg")
                .requires(source -> source.hasPermissionLevel(2))
                .then(CommandManager.literal("start").executes(ctx -> executeStart(ctx.getSource())))
                .then(CommandManager.literal("stop").executes(ctx -> executeStop(ctx.getSource())))
                .then(CommandManager.literal("autosetup").executes(ctx -> executeAutoSetup(ctx.getSource())))
                .then(CommandManager.literal("status").executes(ctx -> executeStatus(ctx.getSource())))
                .then(CommandManager.literal("reload").executes(ctx -> executeReload(ctx.getSource())))
                .then(CommandManager.literal("debug")
                        .executes(ctx -> executeDebugToggle(ctx.getSource()))
                        .then(CommandManager.argument("enabled", BoolArgumentType.bool())
                                .executes(ctx -> executeDebugSet(ctx.getSource(), BoolArgumentType.getBool(ctx, "enabled")))))
                .then(CommandManager.literal("leave")
                        .executes(ctx -> executeLeaveSelf(ctx.getSource()))
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .executes(ctx -> executeLeavePlayer(ctx.getSource(), EntityArgumentType.getPlayer(ctx, "player")))))
                .then(CommandManager.literal("join")
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .then(CommandManager.argument("team", StringArgumentType.word())
                                        .suggests((ctx, builder) -> {
                                            HungerGamesGame game = getGame();
                                            if (game != null) {
                                                game.getTeamManager().getAllTeams().forEach(t -> builder.suggest(t.getId()));
                                            }
                                            return builder.buildFuture();
                                        })
                                        .executes(ctx -> executeJoin(
                                                ctx.getSource(),
                                                EntityArgumentType.getPlayer(ctx, "player"),
                                                StringArgumentType.getString(ctx, "team")
                                        )))))
                .then(CommandManager.literal("leader")
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .executes(ctx -> executeLeader(ctx.getSource(), EntityArgumentType.getPlayer(ctx, "player")))))
                .then(CommandManager.literal("setlobbyspawn")
                        .executes(ctx -> executeSetLobbySpawn(ctx.getSource())))
                .then(CommandManager.literal("setcenter")
                        .executes(ctx -> executeSetCenter(ctx.getSource())))
                .then(CommandManager.literal("setspawn")
                        .then(CommandManager.argument("team", StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    HungerGamesGame game = getGame();
                                    if (game != null) {
                                        game.getTeamManager().getAllTeams().forEach(t -> builder.suggest(t.getId()));
                                    }
                                    return builder.buildFuture();
                                })
                                .then(CommandManager.argument("slot", IntegerArgumentType.integer(1, 10))
                                        .executes(ctx -> executeSetSpawn(
                                                ctx.getSource(),
                                                StringArgumentType.getString(ctx, "team"),
                                                IntegerArgumentType.getInteger(ctx, "slot")
                                        )))));

        dispatcher.register(hgCommand);

        // Core namespace /mcfeast
        dispatcher.register(CommandManager.literal("mcfeast")
                .requires(source -> source.hasPermissionLevel(2))
                .executes(ctx -> executeStatus(ctx.getSource()))
                .then(CommandManager.literal("status").executes(ctx -> executeStatus(ctx.getSource())))
                .then(CommandManager.literal("reload").executes(ctx -> executeReload(ctx.getSource())))
                .then(CommandManager.literal("start").executes(ctx -> executeStart(ctx.getSource())))
                .then(CommandManager.literal("stop").executes(ctx -> executeStop(ctx.getSource()))));

        // Aliases /hgstart and /hgstop
        dispatcher.register(CommandManager.literal("hgstart")
                .requires(source -> source.hasPermissionLevel(2))
                .executes(ctx -> executeStart(ctx.getSource())));

        dispatcher.register(CommandManager.literal("hgstop")
                .requires(source -> source.hasPermissionLevel(2))
                .executes(ctx -> executeStop(ctx.getSource())));

        // Player /lobby command (available to all players)
        dispatcher.register(CommandManager.literal("lobby")
                .executes(ctx -> executeLobby(ctx.getSource())));

        dispatcher.register(CommandManager.literal("spawn")
                .executes(ctx -> executeLobby(ctx.getSource())));

        // Admin & Staff spectator command
        dispatcher.register(CommandManager.literal("spec")
                .requires(source -> source.hasPermissionLevel(2))
                .executes(ctx -> executeSpecToggle(ctx.getSource()))
                .then(CommandManager.literal("lobby").executes(ctx -> executeSpecLobby(ctx.getSource())))
                .then(CommandManager.argument("target", EntityArgumentType.player())
                        .executes(ctx -> executeSpecTarget(ctx.getSource(), EntityArgumentType.getPlayer(ctx, "target")))));

        dispatcher.register(CommandManager.literal("spectate")
                .requires(source -> source.hasPermissionLevel(2))
                .executes(ctx -> executeSpecToggle(ctx.getSource()))
                .then(CommandManager.argument("target", EntityArgumentType.player())
                        .executes(ctx -> executeSpecTarget(ctx.getSource(), EntityArgumentType.getPlayer(ctx, "target")))));
    }

    private static HungerGamesGame getGame() {
        GameManager gm = GameManager.getInstance();
        if (gm != null && gm.getActiveGame() instanceof HungerGamesGame hg) {
            return hg;
        }
        return null;
    }

    private static int executeStart(ServerCommandSource source) {
        HungerGamesGame game = getGame();
        if (game == null) {
            source.sendError(Text.literal("Игра Hunger Games не инициализирована."));
            return 0;
        }
        if (game.isRunning()) {
            source.sendError(Text.literal("Игра уже запущена!"));
            return 0;
        }
        game.start();
        source.sendMessage(Text.literal("Команда старта выполнена.").formatted(Formatting.GREEN));
        return 1;
    }

    private static int executeStop(ServerCommandSource source) {
        HungerGamesGame game = getGame();
        if (game == null) {
            source.sendError(Text.literal("Игра Hunger Games не инициализирована."));
            return 0;
        }
        game.stop();
        source.sendMessage(Text.literal("Игра остановлена.").formatted(Formatting.RED));
        return 1;
    }

    private static int executeAutoSetup(ServerCommandSource source) {
        HungerGamesGame game = getGame();
        if (game == null) return 0;

        if (source.getServer().getPlayerManager().getCurrentPlayerCount() < 1) {
            source.sendError(Text.literal("На сервере нет игроков для авто-распределения!"));
            return 0;
        }

        game.getTeamManager().autoSetupOnlinePlayers();
        source.sendMessage(Text.literal("[MCFeast] Авто-распределение успешно завершено.").formatted(Formatting.GREEN));

        for (GameTeam team : game.getTeamManager().getAllTeams()) {
            if (team.hasLeader()) {
                ServerPlayerEntity leader = source.getServer().getPlayerManager().getPlayer(team.getLeaderUuid());
                if (leader != null) {
                    leader.sendMessage(Text.literal("Вы назначены лидером команды: ").formatted(Formatting.GOLD)
                            .append(Text.literal(team.getDisplayName()).formatted(team.getColor(), Formatting.BOLD)), false);
                }
            }
        }
        return 1;
    }

    private static int executeLeaveSelf(ServerCommandSource source) {
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError(Text.literal("Эту команду может использовать только игрок."));
            return 0;
        }
        return removePlayerFromGame(source, player);
    }

    private static int executeLeavePlayer(ServerCommandSource source, ServerPlayerEntity player) {
        return removePlayerFromGame(source, player);
    }

    private static int removePlayerFromGame(ServerCommandSource source, ServerPlayerEntity player) {
        HungerGamesGame game = getGame();
        if (game == null) return 0;

        GameTeam currentTeam = game.getTeamManager().getPlayerTeam(player);
        if (currentTeam == null) {
            source.sendError(Text.literal("Игрок " + player.getName().getString() + " не состоит в команде."));
            return 0;
        }

        if (currentTeam.isLeader(player.getUuid())) {
            currentTeam.setLeaderUuid(null);
            source.getServer().getPlayerManager().broadcast(
                    Text.literal("[MCFeast] Лидер команды " + currentTeam.getDisplayName() + " покинул пост.").formatted(Formatting.YELLOW),
                    false
            );
        }

        game.getTeamManager().removePlayerFromTeam(player.getUuid());
        source.sendMessage(Text.literal("Игрок " + player.getName().getString() + " покинул команду.").formatted(Formatting.GREEN));
        player.sendMessage(Text.literal("Вы покинули команду и переведены в наблюдатели.").formatted(Formatting.YELLOW), false);
        return 1;
    }

    private static int executeJoin(ServerCommandSource source, ServerPlayerEntity player, String teamId) {
        HungerGamesGame game = getGame();
        if (game == null) return 0;

        GameTeam targetTeam = game.getTeamManager().getTeam(teamId);
        if (targetTeam == null) {
            source.sendError(Text.literal("Команда '" + teamId + "' не найдена!"));
            return 0;
        }

        game.getTeamManager().addPlayerToTeam(player, targetTeam);
        source.sendMessage(Text.literal("Игрок " + player.getName().getString() + " добавлен в команду ")
                .formatted(Formatting.GREEN)
                .append(Text.literal(targetTeam.getDisplayName()).formatted(targetTeam.getColor(), Formatting.BOLD)));
        return 1;
    }

    private static int executeLeader(ServerCommandSource source, ServerPlayerEntity player) {
        HungerGamesGame game = getGame();
        if (game == null) return 0;

        GameTeam team = game.getTeamManager().getPlayerTeam(player);
        if (team == null) {
            source.sendError(Text.literal("Игрок не состоит ни в одной команде!"));
            return 0;
        }

        game.getTeamManager().setTeamLeader(team, player);
        Text broadcastMsg = Text.literal("Лидером команды ")
                .formatted(Formatting.GOLD)
                .append(Text.literal(team.getDisplayName()).formatted(team.getColor(), Formatting.BOLD))
                .append(Text.literal(" назначен " + player.getName().getString() + "!").formatted(Formatting.GOLD));

        source.getServer().getPlayerManager().broadcast(broadcastMsg, false);
        return 1;
    }

    private static int executeSetSpawn(ServerCommandSource source, String teamId, int slot) {
        HungerGamesGame game = getGame();
        if (game == null) return 0;

        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError(Text.literal("Только игрок может устанавливать точку спавна."));
            return 0;
        }

        GameTeam team = game.getTeamManager().getTeam(teamId);
        if (team == null) {
            source.sendError(Text.literal("Неверный ID команды: " + teamId));
            return 0;
        }

        SpawnPoint sp = SpawnPoint.fromPlayer(player);
        int slotIndex = slot - 1;
        team.setSpawn(slotIndex, sp);

        HungerGamesConfig.TeamConfig tc = game.getConfig().teams.get(teamId.toLowerCase());
        if (tc != null) {
            while (tc.spawns.size() <= slotIndex) {
                tc.spawns.add(null);
            }
            tc.spawns.set(slotIndex, sp);
            ConfigManager.saveConfig();
        }

        source.sendMessage(Text.literal(String.format("Точка спавна #%d для команды %s установлена!", slot, team.getDisplayName()))
                .formatted(Formatting.GREEN));
        return 1;
    }

    private static int executeSetLobbySpawn(ServerCommandSource source) {
        HungerGamesGame game = getGame();
        if (game == null) return 0;

        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError(Text.literal("Только игрок может устанавливать точку спавна лобби."));
            return 0;
        }

        SpawnPoint sp = SpawnPoint.fromPlayer(player);
        game.getConfig().lobbySpawn = sp;
        game.getConfig().lobbyDimension = sp.getDimension();
        ConfigManager.saveConfig();

        source.sendMessage(Text.literal("Точка спавна Лобби успешно установлена в измерении " + sp.getDimension())
                .formatted(Formatting.GREEN));
        return 1;
    }

    private static int executeSetCenter(ServerCommandSource source) {
        HungerGamesGame game = getGame();
        if (game == null) return 0;

        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError(Text.literal("Только игрок может устанавливать центр арены."));
            return 0;
        }

        game.getConfig().centerX = player.getX();
        game.getConfig().centerZ = player.getZ();
        game.getConfig().gameDimension = player.getServerWorld().getRegistryKey().getValue().toString();
        ConfigManager.saveConfig();

        source.sendMessage(Text.literal(String.format("Центр арены установлен: [%.1f, %.1f] в мире %s",
                player.getX(), player.getZ(), game.getConfig().gameDimension)).formatted(Formatting.GREEN));
        return 1;
    }

    private static int executeLobby(ServerCommandSource source) {
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError(Text.literal("Только игрок может телепортироваться в лобби."));
            return 0;
        }

        HungerGamesGame game = getGame();
        if (game != null && game.isRunning()) {
            GameTeam team = game.getTeamManager().getPlayerTeam(player);
            if (team != null && !player.isSpectator()) {
                source.sendError(Text.literal("Вы находитесь в активной игре! Для выхода используйте /hg leave."));
                return 0;
            }
        }

        SpawnPoint lobbySpawn = (game != null && game.getConfig().lobbySpawn != null)
                ? game.getConfig().lobbySpawn
                : new SpawnPoint(0.5, 65.0, 0.5, 0, 0, "mcfeast:lobby");

        lobbySpawn.teleport(player);
        if (!player.isCreative() && !player.isSpectator()) {
            player.changeGameMode(net.minecraft.world.GameMode.ADVENTURE);
        }
        player.changeGameMode(net.minecraft.world.GameMode.ADVENTURE);
        player.sendMessage(Text.literal("Вы телепортированы в Лобби.").formatted(Formatting.GREEN), false);
        return 1;
    }

    private static int executeSpecToggle(ServerCommandSource source) {
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError(Text.literal("Команду спектатора может выполнять только игрок."));
            return 0;
        }

        HungerGamesGame game = getGame();
        if (player.isSpectator()) {
            // Already spectator -> return to lobby
            SpawnPoint lobbySpawn = (game != null && game.getConfig().lobbySpawn != null)
                    ? game.getConfig().lobbySpawn
                    : new SpawnPoint(0, 5, 0, 0, 0, "mcfeast:lobby");
            lobbySpawn.teleport(player);
            player.changeGameMode(net.minecraft.world.GameMode.ADVENTURE);
            player.sendMessage(Text.literal("Режим наблюдения отключен. Вы возвращены в Лобби.").formatted(Formatting.YELLOW), false);
            return 1;
        } else {
            // Enter spectator
            player.changeGameMode(net.minecraft.world.GameMode.SPECTATOR);
            if (game != null && game.isRunning()) {
                SpawnPoint arenaCenter = new SpawnPoint(game.getConfig().centerX, 120, game.getConfig().centerZ, 0, 0, game.getConfig().gameDimension);
                arenaCenter.teleport(player);
                player.sendMessage(Text.literal("§aВы перешли в режим Наблюдателя арены! Нажмите ЛКМ по игроку для вида от первого лица."), false);
            } else {
                player.sendMessage(Text.literal("§aВы перешли в режим Наблюдателя."), false);
            }
            return 1;
        }
    }

    private static int executeSpecTarget(ServerCommandSource source, ServerPlayerEntity target) {
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) return 0;

        player.changeGameMode(net.minecraft.world.GameMode.SPECTATOR);
        player.teleport(target.getServerWorld(), target.getX(), target.getY() + 1.0, target.getZ(), target.getYaw(), target.getPitch());
        player.sendMessage(Text.literal("§aНаблюдение за игроком: §e" + target.getName().getString()), false);
        return 1;
    }

    private static int executeSpecLobby(ServerCommandSource source) {
        return executeLobby(source);
    }

    private static int executeDebugToggle(ServerCommandSource source) {
        HungerGamesGame game = getGame();
        if (game == null) return 0;

        boolean newDebug = !game.getConfig().debugMode;
        game.getConfig().debugMode = newDebug;
        ConfigManager.saveConfig();

        source.sendMessage(Text.literal("[MCFeast] DEBUG MODE: " + (newDebug ? "ВКЛЮЧЕН" : "ВЫКЛЮЧЕН"))
                .formatted(newDebug ? Formatting.GREEN : Formatting.RED, Formatting.BOLD));
        return 1;
    }

    private static int executeDebugSet(ServerCommandSource source, boolean enabled) {
        HungerGamesGame game = getGame();
        if (game == null) return 0;

        game.getConfig().debugMode = enabled;
        ConfigManager.saveConfig();

        source.sendMessage(Text.literal("[MCFeast] DEBUG MODE: " + (enabled ? "ВКЛЮЧЕН" : "ВЫКЛЮЧЕН"))
                .formatted(enabled ? Formatting.GREEN : Formatting.RED, Formatting.BOLD));
        return 1;
    }

    private static int executeReload(ServerCommandSource source) {
        ConfigManager.loadConfig();
        HungerGamesGame game = getGame();
        if (game != null) {
            game.initTeamsFromConfig();
        }
        source.sendMessage(Text.literal("[MCFeast] Конфигурация успешно перезагружена.").formatted(Formatting.GREEN));
        return 1;
    }

    private static int executeStatus(ServerCommandSource source) {
        HungerGamesGame game = getGame();
        if (game == null) return 0;

        source.sendMessage(Text.literal("§6--- Статус MCFeast Hunger Games ---"));
        source.sendMessage(Text.literal("Состояние: §e" + game.getState().name()));
        source.sendMessage(Text.literal("PvP: " + (game.isPvpEnabled() ? "§aВкл" : "§cВыкл")));
        source.sendMessage(Text.literal("Ад: " + (game.isNetherAllowed() ? "§aРазрешен" : "§cЗакрыт")));
        source.sendMessage(Text.literal("Респавны: " + (game.isRespawnAllowed() ? "§aВключены" : "§cОтключены")));
        source.sendMessage(Text.literal("Debug режим: " + (game.getConfig().debugMode ? "§aВКЛ" : "§7ВЫКЛ")));

        for (GameTeam team : game.getTeamManager().getAllTeams()) {
            String leaderName = "нет";
            if (team.hasLeader()) {
                ServerPlayerEntity l = source.getServer().getPlayerManager().getPlayer(team.getLeaderUuid());
                leaderName = l != null ? l.getName().getString() : team.getLeaderUuid().toString().substring(0, 8);
            }
            source.sendMessage(Text.literal(String.format("Команда %s (ID: %s): Игроков: %d, Лидер: %s",
                    team.getDisplayName(), team.getId(), team.getMemberUuids().size(), leaderName)).formatted(team.getColor()));
        }
        return 1;
    }
}
