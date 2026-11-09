package com.avelc.mcfeast.lobby;

import com.avelc.mcfeast.config.ConfigManager;
import com.avelc.mcfeast.core.game.GameManager;
import com.avelc.mcfeast.core.team.GameTeam;
import com.avelc.mcfeast.core.team.TeamManager;
import com.avelc.mcfeast.game.hg.HungerGamesGame;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.GameMode;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class LobbyGuiManager {
    public static final String LOBBY_TAG = "[Предмет Лобби]";

    public static ItemStack createTeamSelectorItem() {
        ItemStack stack = new ItemStack(Items.COMPASS);
        stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal("§b§lВыбор Команды §7(ПКМ)"));
        stack.set(DataComponentTypes.LORE, new LoreComponent(List.of(
                Text.literal("§7Нажмите ПКМ, чтобы выбрать"),
                Text.literal("§7свою команду на турнир!"),
                Text.literal("§8" + LOBBY_TAG)
        )));
        stack.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
        return stack;
    }

    public static ItemStack createRulesItem() {
        ItemStack stack = new ItemStack(Items.BOOK);
        stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal("§e§lПравила Турнира §7(ПКМ)"));
        stack.set(DataComponentTypes.LORE, new LoreComponent(List.of(
                Text.literal("§7Нажмите ПКМ, чтобы прочитать"),
                Text.literal("§7правила Голодных Игр и Лидеров!"),
                Text.literal("§8" + LOBBY_TAG)
        )));
        return stack;
    }

    public static ItemStack createAdminItem() {
        ItemStack stack = new ItemStack(Items.NETHER_STAR);
        stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal("§c§lПанель Управления §7(ПКМ)"));
        stack.set(DataComponentTypes.LORE, new LoreComponent(List.of(
                Text.literal("§7Быстрое управление турниром"),
                Text.literal("§7для организаторов и судей."),
                Text.literal("§8" + LOBBY_TAG)
        )));
        stack.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
        return stack;
    }

    public static boolean isLobbyItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        var lore = stack.get(DataComponentTypes.LORE);
        if (lore != null) {
            for (Text line : lore.lines()) {
                if (line.getString().contains(LOBBY_TAG)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static void giveLobbyItems(ServerPlayerEntity player) {
        if (player == null) return;
        var inv = player.getInventory();

        if (!isLobbyItem(inv.getStack(0))) {
            inv.setStack(0, createTeamSelectorItem());
        }
        if (!isLobbyItem(inv.getStack(4))) {
            inv.setStack(4, createRulesItem());
        }
        if (player.hasPermissionLevel(2) || player.isCreative()) {
            if (!isLobbyItem(inv.getStack(8))) {
                inv.setStack(8, createAdminItem());
            }
        }
        player.playerScreenHandler.syncState();
    }

    public static void clearLobbyItems(ServerPlayerEntity player) {
        if (player == null) return;
        var inv = player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stack = inv.getStack(i);
            if (isLobbyItem(stack)) {
                inv.setStack(i, ItemStack.EMPTY);
            }
        }
        player.playerScreenHandler.syncState();
    }

    public static boolean handleItemUse(ServerPlayerEntity player, ItemStack stack) {
        if (!isLobbyItem(stack)) return false;

        if (stack.getItem() == Items.COMPASS) {
            openTeamSelector(player);
            return true;
        } else if (stack.getItem() == Items.BOOK) {
            showRules(player);
            return true;
        } else if (stack.getItem() == Items.NETHER_STAR) {
            if (player.hasPermissionLevel(2) || player.isCreative()) {
                openAdminPanel(player);
            } else {
                player.sendMessage(Text.literal("§cУ вас нет прав для доступа к панели управления!"), true);
            }
            return true;
        }
        return false;
    }

    public static void openTeamSelector(ServerPlayerEntity player) {
        HungerGamesGame game = getGame();
        if (game == null) return;
        TeamManager tm = game.getTeamManager();

        SimpleInventory inv = new SimpleInventory(27);
        ItemStack filler = new ItemStack(Items.GRAY_STAINED_GLASS_PANE);
        filler.set(DataComponentTypes.CUSTOM_NAME, Text.literal(" "));
        for (int i = 0; i < 27; i++) {
            inv.setStack(i, filler.copy());
        }

        int[] slots = {10, 12, 14, 16};
        String[] teamIds = {"red", "blue", "green", "yellow"};

        for (int i = 0; i < teamIds.length; i++) {
            String tid = teamIds[i];
            GameTeam team = tm.getTeam(tid);
            if (team == null) continue;

            ItemStack item = switch (tid) {
                case "red" -> new ItemStack(Items.RED_WOOL);
                case "blue" -> new ItemStack(Items.CYAN_WOOL);
                case "green" -> new ItemStack(Items.LIME_WOOL);
                case "yellow" -> new ItemStack(Items.YELLOW_WOOL);
                default -> new ItemStack(Items.WHITE_WOOL);
            };

            Set<UUID> members = team.getMemberUuids();
            List<Text> lore = new ArrayList<>();
            lore.add(Text.literal(String.format("§7Игроков: §e%d/4", members.size())));
            lore.add(Text.literal(" "));
            lore.add(Text.literal("§7Состав команды:"));
            if (members.isEmpty()) {
                lore.add(Text.literal(" §8(Пусто)"));
            } else {
                for (UUID uid : members) {
                    var member = player.getServer().getPlayerManager().getPlayer(uid);
                    String name = member != null ? member.getName().getString() : uid.toString().substring(0, 8);
                    boolean isLeader = team.isLeader(uid);
                    lore.add(Text.literal(String.format(" §8· §f%s %s", name, isLeader ? "§6★ Лидер" : "")));
                }
            }
            lore.add(Text.literal(" "));
            if (team.contains(player.getUuid())) {
                lore.add(Text.literal("§a✔ Вы уже в этой команде!"));
                item.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
            } else if (members.size() >= 4) {
                lore.add(Text.literal("§c✖ Команда заполнена!"));
            } else {
                lore.add(Text.literal("§eНажмите, чтобы вступить!"));
            }

            item.set(DataComponentTypes.CUSTOM_NAME, Text.literal("§l" + team.getDisplayName()));
            item.set(DataComponentTypes.LORE, new LoreComponent(lore));
            inv.setStack(slots[i], item);
        }

        // Leave team button
        ItemStack leave = new ItemStack(Items.BARRIER);
        leave.set(DataComponentTypes.CUSTOM_NAME, Text.literal("§c§lПокинуть команду"));
        leave.set(DataComponentTypes.LORE, new LoreComponent(List.of(Text.literal("§7Нажмите, чтобы выйти из команды"))));
        inv.setStack(22, leave);

        player.openHandledScreen(new SimpleNamedScreenHandlerFactory((syncId, playerInv, p) -> {
            return new GenericContainerScreenHandler(ScreenHandlerType.GENERIC_9X3, syncId, playerInv, inv, 3) {
                @Override
                public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity clickingPlayer) {
                    if (slotIndex >= 0 && slotIndex < 27) {
                        if (slotIndex == 10) handleJoin(player, "red");
                        else if (slotIndex == 12) handleJoin(player, "blue");
                        else if (slotIndex == 14) handleJoin(player, "green");
                        else if (slotIndex == 16) handleJoin(player, "yellow");
                        else if (slotIndex == 22) handleLeave(player);
                        sendContentUpdates();
                        return;
                    }
                    if (actionType == SlotActionType.QUICK_MOVE) return;
                    super.onSlotClick(slotIndex, button, actionType, clickingPlayer);
                }

                @Override
                public ItemStack quickMove(PlayerEntity player, int slot) {
                    return ItemStack.EMPTY;
                }

                @Override
                public boolean canUse(PlayerEntity player) {
                    return true;
                }
            };
        }, Text.literal("§b§l✦ Выберите свою Команду ✦")));
    }

    private static void handleJoin(ServerPlayerEntity player, String teamId) {
        HungerGamesGame game = getGame();
        if (game == null) return;
        if (game.isRunning() && !player.hasPermissionLevel(2)) {
            player.sendMessage(Text.literal("§c✖ Матч уже идет! Смена команды заблокирована."), true);
            player.closeHandledScreen();
            return;
        }

        TeamManager tm = game.getTeamManager();
        GameTeam team = tm.getTeam(teamId);
        if (team == null) return;

        if (team.contains(player.getUuid())) {
            player.sendMessage(Text.literal("§a✔ Вы уже состоите в команде: " + team.getDisplayName()), true);
            return;
        }

        if (team.getMemberUuids().size() >= 4) {
            player.playSoundToPlayer(SoundEvents.ENTITY_VILLAGER_NO, SoundCategory.PLAYERS, 1.0f, 1.0f);
            player.sendMessage(Text.literal("§c✖ Команда " + team.getDisplayName() + " уже заполнена (4/4)!"), true);
            return;
        }

        tm.addPlayerToTeam(player, team);
        if (!team.hasLeader()) {
            tm.setTeamLeader(team, player);
        }
        player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), SoundCategory.PLAYERS, 1.0f, 1.4f);
        player.sendMessage(Text.literal("§a✔ Вы вступили в команду: " + team.getDisplayName()).formatted(Formatting.BOLD), true);
        openTeamSelector(player); // refresh
    }

    private static void handleLeave(ServerPlayerEntity player) {
        HungerGamesGame game = getGame();
        if (game == null) return;
        game.getTeamManager().removePlayerFromTeam(player.getUuid());
        player.playSoundToPlayer(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 1.0f, 0.8f);
        player.sendMessage(Text.literal("§e✔ Вы вышли из команды."), true);
        openTeamSelector(player); // refresh
    }

    public static void openAdminPanel(ServerPlayerEntity player) {
        HungerGamesGame game = getGame();
        if (game == null) return;

        SimpleInventory inv = new SimpleInventory(27);
        ItemStack filler = new ItemStack(Items.GRAY_STAINED_GLASS_PANE);
        filler.set(DataComponentTypes.CUSTOM_NAME, Text.literal(" "));
        for (int i = 0; i < 27; i++) {
            inv.setStack(i, filler.copy());
        }

        // Start
        ItemStack start = new ItemStack(Items.EMERALD_BLOCK);
        start.set(DataComponentTypes.CUSTOM_NAME, Text.literal("§a§l▶ Запустить Турнир"));
        start.set(DataComponentTypes.LORE, new LoreComponent(List.of(
                Text.literal("§7Начать отсчет и матч"),
                Text.literal("§8Команда: /hg start")
        )));
        inv.setStack(10, start);

        // Skip Phase
        ItemStack skip = new ItemStack(Items.GOLD_BLOCK);
        skip.set(DataComponentTypes.CUSTOM_NAME, Text.literal("§6§l⏩ Пропустить Фазу"));
        skip.set(DataComponentTypes.LORE, new LoreComponent(List.of(
                Text.literal("§7Перейти к следующему этапу матча"),
                Text.literal("§8Команда: /hg skip")
        )));
        inv.setStack(12, skip);

        // Stop
        ItemStack stop = new ItemStack(Items.REDSTONE_BLOCK);
        stop.set(DataComponentTypes.CUSTOM_NAME, Text.literal("§c§l⏹ Остановить Турнир"));
        stop.set(DataComponentTypes.LORE, new LoreComponent(List.of(
                Text.literal("§7Принудительно вернуть всех в лобби"),
                Text.literal("§8Команда: /hg stop")
        )));
        inv.setStack(14, stop);

        // Debug Toggle
        boolean debug = game.getConfig().debugMode;
        ItemStack debugItem = new ItemStack(debug ? Items.REDSTONE_TORCH : Items.LEVER);
        debugItem.set(DataComponentTypes.CUSTOM_NAME, Text.literal("§e§l⚡ Режим Debug: " + (debug ? "§aВКЛ" : "§cВЫКЛ")));
        debugItem.set(DataComponentTypes.LORE, new LoreComponent(List.of(
                Text.literal("§7Сокращенное время фаз (по 10 сек)"),
                Text.literal("§8Нажмите для переключения")
        )));
        inv.setStack(16, debugItem);

        // Spectate
        ItemStack spec = new ItemStack(Items.ENDER_EYE);
        spec.set(DataComponentTypes.CUSTOM_NAME, Text.literal("§d§l👁 Режим Зрителя (Spectator)"));
        spec.set(DataComponentTypes.LORE, new LoreComponent(List.of(
                Text.literal("§7Переключить свой режим зрителя"),
                Text.literal("§8Команда: /spectate")
        )));
        inv.setStack(22, spec);

        player.openHandledScreen(new SimpleNamedScreenHandlerFactory((syncId, playerInv, p) -> {
            return new GenericContainerScreenHandler(ScreenHandlerType.GENERIC_9X3, syncId, playerInv, inv, 3) {
                @Override
                public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity clickingPlayer) {
                    if (slotIndex >= 0 && slotIndex < 27) {
                        if (slotIndex == 10) {
                            player.closeHandledScreen();
                            player.getServer().getCommandManager().executeWithPrefix(player.getCommandSource(), "hg start");
                        } else if (slotIndex == 12) {
                            player.closeHandledScreen();
                            player.getServer().getCommandManager().executeWithPrefix(player.getCommandSource(), "hg skip");
                        } else if (slotIndex == 14) {
                            player.closeHandledScreen();
                            player.getServer().getCommandManager().executeWithPrefix(player.getCommandSource(), "hg stop");
                        } else if (slotIndex == 16) {
                            game.getConfig().debugMode = !game.getConfig().debugMode;
                            ConfigManager.saveConfig();
                            player.playSoundToPlayer(SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.PLAYERS, 1.0f, 1.2f);
                            openAdminPanel(player);
                        } else if (slotIndex == 22) {
                            player.closeHandledScreen();
                            player.getServer().getCommandManager().executeWithPrefix(player.getCommandSource(), "spectate");
                        }
                        sendContentUpdates();
                        return;
                    }
                    if (actionType == SlotActionType.QUICK_MOVE) return;
                    super.onSlotClick(slotIndex, button, actionType, clickingPlayer);
                }

                @Override
                public ItemStack quickMove(PlayerEntity player, int slot) {
                    return ItemStack.EMPTY;
                }

                @Override
                public boolean canUse(PlayerEntity player) {
                    return true;
                }
            };
        }, Text.literal("§4§l⚙ Панель Организатора MCFeast")));
    }

    public static void showRules(ServerPlayerEntity player) {
        if (player == null) return;
        player.playSoundToPlayer(SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.PLAYERS, 1.0f, 1.0f);
        player.sendMessage(Text.literal("§6§l═══════════ ПРАВИЛА ТУРНИРА MCFEAST ═══════════"));
        player.sendMessage(Text.literal("§e1. Команды и Лидеры: §fВ каждой команде есть Лидер (★). Пока Лидер жив, павшие игроки возрождаются через 5 секунд!"));
        player.sendMessage(Text.literal("§e2. Смерть Лидера: §fЕсли Лидер умирает, бьет гром, и возрождения для всей команды отключаются навсегда!"));
        player.sendMessage(Text.literal("§e3. Компас слежения: §fПКМ по компасу переключает цель (Лидер команды ➔ Центр арены) с дистанцией и здоровьем."));
        player.sendMessage(Text.literal("§e4. Фаза Развития (5 мин): §fPvP выключено, сохранение инвентаря включено. Добывайте ресурсы!"));
        player.sendMessage(Text.literal("§e5. Ад и Токсичность: §fПорталы в Ад открываются во 2 фазе. За 60с до закрытия поступают предупреждения."));
        player.sendMessage(Text.literal("§f   Выход из Ада открыт всегда, но нахождение там после закрытия накладывает нарастающий яд!"));
        player.sendMessage(Text.literal("§e6. Внезапная Смерть: §fГраница карты сжимается до 50 блоков к центру. Побеждает последняя выжившая команда!"));
        player.sendMessage(Text.literal("§6§l══════════════════════════════════════════════════"));
    }

    private static HungerGamesGame getGame() {
        GameManager gm = GameManager.getInstance();
        if (gm != null && gm.getActiveGame() instanceof HungerGamesGame hg) {
            return hg;
        }
        return null;
    }
}
