package com.avelc.mcfeast.game.hg.spectator;

import com.avelc.mcfeast.config.ConfigManager;
import com.avelc.mcfeast.config.HungerGamesConfig;
import com.avelc.mcfeast.core.team.GameTeam;
import com.avelc.mcfeast.core.team.TeamManager;
import com.avelc.mcfeast.game.hg.HungerGamesGame;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.GameMode;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class SpectatorManager {
    public static final String SPECTATOR_TAG = "[Предмет Зрителя]";

    private final HungerGamesGame game;
    private final Set<UUID> activeSpectators = ConcurrentHashMap.newKeySet();
    private final Map<UUID, UUID> spectatingTarget = new ConcurrentHashMap<>();

    public SpectatorManager(HungerGamesGame game) {
        this.game = game;
    }

    public static ItemStack createPrevItem() {
        ItemStack stack = new ItemStack(Items.ARROW);
        stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal("§a§l◀ Предыдущий игрок §7(ПКМ)"));
        stack.set(DataComponentTypes.LORE, new LoreComponent(List.of(
                Text.literal("§7Переключиться на наблюдение"),
                Text.literal("§7за предыдущим живым игроком."),
                Text.literal("§8" + SPECTATOR_TAG)
        )));
        return stack;
    }

    public static ItemStack createSelectorItem() {
        ItemStack stack = new ItemStack(Items.COMPASS);
        stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal("§b§l✦ Выбор игрока §7(ПКМ)"));
        stack.set(DataComponentTypes.LORE, new LoreComponent(List.of(
                Text.literal("§7Открыть список живых игроков"),
                Text.literal("§7для наблюдения от первого лица."),
                Text.literal("§8" + SPECTATOR_TAG)
        )));
        stack.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
        return stack;
    }

    public static ItemStack createNextItem() {
        ItemStack stack = new ItemStack(Items.ARROW);
        stack.set(DataComponentTypes.CUSTOM_NAME, Text.literal("§a§l▶ Следующий игрок §7(ПКМ)"));
        stack.set(DataComponentTypes.LORE, new LoreComponent(List.of(
                Text.literal("§7Переключиться на наблюдение"),
                Text.literal("§7за следующим живым игроком."),
                Text.literal("§8" + SPECTATOR_TAG)
        )));
        return stack;
    }

    public static boolean isSpectatorItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        var lore = stack.get(DataComponentTypes.LORE);
        if (lore != null) {
            for (Text line : lore.lines()) {
                if (line.getString().contains(SPECTATOR_TAG)) {
                    return true;
                }
            }
        }
        return false;
    }

    public void giveSpectatorItems(ServerPlayerEntity player) {
        if (player == null) return;
        var inv = player.getInventory();
        inv.clear();
        inv.setStack(0, createPrevItem());
        inv.setStack(4, createSelectorItem());
        inv.setStack(8, createNextItem());
        player.playerScreenHandler.syncState();
    }

    public static boolean handleItemUse(ServerPlayerEntity player, ItemStack stack) {
        if (!isSpectatorItem(stack)) return false;
        HungerGamesGame g = HungerGamesGame.getInstance();
        if (g == null) return false;
        SpectatorManager sm = g.getSpectatorManager();
        if (sm == null) return false;

        if (stack.getItem() == Items.COMPASS) {
            sm.openPlayerSelector(player);
            return true;
        } else if (stack.getItem() == Items.ARROW) {
            String name = stack.getName().getString();
            if (name.contains("Предыдущий")) {
                sm.cycleSpectate(player, -1);
            } else {
                sm.cycleSpectate(player, 1);
            }
            return true;
        }
        return false;
    }

    public void registerSpectator(ServerPlayerEntity player) {
        if (player == null) return;
        activeSpectators.add(player.getUuid());

        HungerGamesConfig cfg = ConfigManager.getConfig();
        String mode = cfg.spectatorMode != null ? cfg.spectatorMode.toUpperCase() : "FIRST_PERSON";

        if ("GHOST_ADVENTURE".equals(mode)) {
            player.changeGameMode(GameMode.ADVENTURE);
            player.getAbilities().allowFlying = true;
            player.getAbilities().flying = true;
            player.getAbilities().invulnerable = true;
            player.sendAbilitiesUpdate();
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, Integer.MAX_VALUE, 0, false, false, false));

            giveSpectatorItems(player);
            ServerWorld gw = game.getArenaManager().getGameWorld();
            if (gw != null) {
                player.teleport(gw, cfg.centerX, 120.0, cfg.centerZ, 0f, 0f);
            }
            player.sendMessage(Text.literal("§6[Spectator] §eРежим Призрачного Полета активен. Блоки осязаемы!").formatted(Formatting.GOLD), false);
        } else {
            // Default FIRST_PERSON
            player.changeGameMode(GameMode.SPECTATOR);
            giveSpectatorItems(player);

            ServerPlayerEntity target = findInitialTarget(player);
            if (target != null) {
                spectatePlayer(player, target);
            } else {
                ServerWorld gw = game.getArenaManager().getGameWorld();
                if (gw != null) {
                    player.teleport(gw, cfg.centerX, 120.0, cfg.centerZ, 0f, 0f);
                }
            }
            player.sendMessage(Text.literal("§6[Spectator] §eВы выбыли! Наблюдение зафиксировано от 1-го лица живых игроков.").formatted(Formatting.GOLD), false);
        }
    }

    public void unregisterSpectator(UUID uuid) {
        activeSpectators.remove(uuid);
        spectatingTarget.remove(uuid);
    }

    public boolean isSpectator(UUID uuid) {
        return activeSpectators.contains(uuid);
    }

    public void clearAll() {
        activeSpectators.clear();
        spectatingTarget.clear();
    }

    public void tick(MinecraftServer server) {
        if (server == null || activeSpectators.isEmpty()) return;

        HungerGamesConfig cfg = ConfigManager.getConfig();
        boolean lockFirstPerson = cfg.spectatorLockFirstPerson;
        String mode = cfg.spectatorMode != null ? cfg.spectatorMode.toUpperCase() : "FIRST_PERSON";

        List<ServerPlayerEntity> alivePlayers = getAlivePlayers(server);

        for (UUID specId : new ArrayList<>(activeSpectators)) {
            ServerPlayerEntity spec = server.getPlayerManager().getPlayer(specId);
            if (spec == null || !spec.isAlive()) {
                activeSpectators.remove(specId);
                spectatingTarget.remove(specId);
                continue;
            }

            // Admins / judges can freely fly in spectator mode
            if (spec.hasPermissionLevel(2) || spec.isCreative()) {
                continue;
            }

            if ("GHOST_ADVENTURE".equals(mode)) {
                if (spec.interactionManager.getGameMode() != GameMode.ADVENTURE) {
                    spec.changeGameMode(GameMode.ADVENTURE);
                }
                if (!spec.getAbilities().allowFlying || !spec.getAbilities().flying) {
                    spec.getAbilities().allowFlying = true;
                    spec.getAbilities().flying = true;
                    spec.getAbilities().invulnerable = true;
                    spec.sendAbilitiesUpdate();
                }
                if (!spec.hasStatusEffect(StatusEffects.INVISIBILITY)) {
                    spec.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, Integer.MAX_VALUE, 0, false, false, false));
                }
                // Anti-underground / void protection
                if (spec.getY() < 50.0) {
                    spec.teleport(spec.getServerWorld(), spec.getX(), 80.0, spec.getZ(), spec.getYaw(), spec.getPitch());
                }
            } else {
                // FIRST_PERSON Mode
                if (spec.interactionManager.getGameMode() != GameMode.SPECTATOR) {
                    spec.changeGameMode(GameMode.SPECTATOR);
                }

                if (alivePlayers.isEmpty()) {
                    continue;
                }

                UUID targetId = spectatingTarget.get(specId);
                ServerPlayerEntity target = (targetId != null) ? server.getPlayerManager().getPlayer(targetId) : null;

                // Check if target is invalid, dead, or disconnected
                if (target == null || !isPlayerAliveAndInGame(target)) {
                    target = findInitialTarget(spec);
                    if (target != null) {
                        spectatePlayer(spec, target);
                    }
                    continue;
                }

                // If player detached camera (pressed Sneak / Shift into free noclip fly)
                if (lockFirstPerson && spec.getCameraEntity() == spec) {
                    spec.teleport(target.getServerWorld(), target.getX(), target.getY(), target.getZ(), target.getYaw(), target.getPitch());
                    spec.setCameraEntity(target);
                    spec.sendMessage(Text.literal("§c⛔ Полет сквозь блоки заблокирован! Наблюдение зафиксировано от 1-го лица.").formatted(Formatting.RED), true);
                }

                // Periodic Actionbar status every 10 ticks
                if (server.getTicks() % 10 == 0 && target != null) {
                    GameTeam team = game.getTeamManager().getPlayerTeam(target);
                    String teamName = (team != null) ? team.getDisplayName() : "Одиночка";
                    double dist = Math.hypot(target.getX() - cfg.centerX, target.getZ() - cfg.centerZ);
                    spec.sendMessage(Text.literal(String.format("§e👁 §f%s §7(%s) §8| §c%.1f❤ §8| §7До центра: §b%dм",
                            target.getName().getString(), teamName, target.getHealth(), (int) dist)), true);
                }
            }
        }
    }

    public void spectatePlayer(ServerPlayerEntity spectator, ServerPlayerEntity target) {
        if (spectator == null || target == null) return;
        spectatingTarget.put(spectator.getUuid(), target.getUuid());

        spectator.teleport(target.getServerWorld(), target.getX(), target.getY(), target.getZ(), target.getYaw(), target.getPitch());
        spectator.setCameraEntity(target);
        spectator.playSoundToPlayer(SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.PLAYERS, 1.0f, 1.4f);

        GameTeam team = game.getTeamManager().getPlayerTeam(target);
        String teamName = (team != null) ? team.getDisplayName() : "Без команды";
        spectator.sendMessage(Text.literal(String.format("§a✔ Вы наблюдаете от лица: §l%s §7(%s)",
                target.getName().getString(), teamName)).formatted(Formatting.GREEN), true);
    }

    public void cycleSpectate(ServerPlayerEntity spectator, int direction) {
        MinecraftServer server = spectator.getServer();
        if (server == null) return;
        List<ServerPlayerEntity> alive = getAlivePlayers(server);
        if (alive.isEmpty()) {
            spectator.sendMessage(Text.literal("§cНет живых игроков для наблюдения!"), true);
            return;
        }

        UUID currentId = spectatingTarget.get(spectator.getUuid());
        int currentIndex = -1;
        for (int i = 0; i < alive.size(); i++) {
            if (alive.get(i).getUuid().equals(currentId)) {
                currentIndex = i;
                break;
            }
        }

        int nextIndex;
        if (currentIndex == -1) {
            nextIndex = 0;
        } else {
            nextIndex = (currentIndex + direction + alive.size()) % alive.size();
        }

        spectatePlayer(spectator, alive.get(nextIndex));
    }

    private ServerPlayerEntity findInitialTarget(ServerPlayerEntity spectator) {
        MinecraftServer server = spectator.getServer();
        if (server == null) return null;

        // 1. Try to find an alive teammate first
        TeamManager tm = game.getTeamManager();
        GameTeam team = tm.getPlayerTeam(spectator);
        if (team != null) {
            for (UUID uid : team.getMemberUuids()) {
                if (uid.equals(spectator.getUuid())) continue;
                ServerPlayerEntity teammate = server.getPlayerManager().getPlayer(uid);
                if (teammate != null && isPlayerAliveAndInGame(teammate)) {
                    return teammate;
                }
            }
        }

        // 2. Otherwise pick any alive player
        List<ServerPlayerEntity> alive = getAlivePlayers(server);
        return alive.isEmpty() ? null : alive.get(0);
    }

    public List<ServerPlayerEntity> getAlivePlayers(MinecraftServer server) {
        List<ServerPlayerEntity> list = new ArrayList<>();
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (isPlayerAliveAndInGame(p)) {
                list.add(p);
            }
        }
        return list;
    }

    public boolean isPlayerAliveAndInGame(ServerPlayerEntity player) {
        if (player == null || !player.isAlive()) return false;
        if (activeSpectators.contains(player.getUuid())) return false;
        if (player.isSpectator() && !player.hasPermissionLevel(2)) return false;
        // Alive in survival
        return player.interactionManager.getGameMode() == GameMode.SURVIVAL;
    }

    public void openPlayerSelector(ServerPlayerEntity spectator) {
        MinecraftServer server = spectator.getServer();
        if (server == null) return;

        List<ServerPlayerEntity> alive = getAlivePlayers(server);
        if (alive.isEmpty()) {
            spectator.sendMessage(Text.literal("§cНет доступных игроков для наблюдения!"), true);
            return;
        }

        int size = Math.min(54, Math.max(27, ((alive.size() + 8) / 9) * 9));
        SimpleInventory inv = new SimpleInventory(size);

        ItemStack filler = new ItemStack(Items.GRAY_STAINED_GLASS_PANE);
        filler.set(DataComponentTypes.CUSTOM_NAME, Text.literal(" "));
        for (int i = 0; i < size; i++) {
            inv.setStack(i, filler.copy());
        }

        UUID currentTarget = spectatingTarget.get(spectator.getUuid());

        for (int i = 0; i < alive.size() && i < size; i++) {
            ServerPlayerEntity target = alive.get(i);
            GameTeam team = game.getTeamManager().getPlayerTeam(target);

            ItemStack item = new ItemStack(Items.PLAYER_HEAD);
            boolean isCurrent = target.getUuid().equals(currentTarget);

            String teamName = (team != null) ? team.getDisplayName() : "Без команды";
            Formatting color = (team != null) ? team.getColor() : Formatting.WHITE;
            boolean isLeader = (team != null && team.isLeader(target.getUuid()));

            item.set(DataComponentTypes.CUSTOM_NAME, Text.literal(target.getName().getString())
                    .formatted(color, Formatting.BOLD));

            List<Text> lore = new ArrayList<>();
            lore.add(Text.literal(String.format("§7Команда: %s", teamName)));
            if (isLeader) {
                lore.add(Text.literal("§6★ Лидер Команды").formatted(Formatting.GOLD, Formatting.BOLD));
            }
            lore.add(Text.literal(String.format("§7Здоровье: §c%.1f §7/ 20 ❤", target.getHealth())));
            lore.add(Text.literal(String.format("§7Координаты: §fX: %d, Y: %d, Z: %d",
                    (int) target.getX(), (int) target.getY(), (int) target.getZ())));
            lore.add(Text.literal(String.format("§7Мир: §e%s", target.getServerWorld().getRegistryKey().getValue().getPath())));
            lore.add(Text.literal(" "));
            if (isCurrent) {
                lore.add(Text.literal("§a✔ Вы сейчас наблюдаете за этим игроком"));
                item.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
            } else {
                lore.add(Text.literal("§eНажмите, чтобы переключить камеру!"));
            }

            item.set(DataComponentTypes.LORE, new LoreComponent(lore));
            inv.setStack(i, item);
        }

        spectator.openHandledScreen(new SimpleNamedScreenHandlerFactory((syncId, playerInv, p) -> {
            return new GenericContainerScreenHandler(size == 54 ? ScreenHandlerType.GENERIC_9X6 : ScreenHandlerType.GENERIC_9X3, syncId, playerInv, inv, size / 9) {
                @Override
                public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity clickingPlayer) {
                    if (slotIndex >= 0 && slotIndex < alive.size()) {
                        ServerPlayerEntity target = alive.get(slotIndex);
                        if (target != null && isPlayerAliveAndInGame(target)) {
                            spectatePlayer(spectator, target);
                            spectator.closeHandledScreen();
                        }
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
        }, Text.literal("§b§l✦ Выберите игрока для наблюдения ✦")));
    }
}
