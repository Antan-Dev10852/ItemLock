package antan.itemlock.command;

import antan.itemlock.ItemLock;
import antan.itemlock.lock.ItemLockEntry;
import antan.itemlock.lock.LockActor;
import antan.itemlock.lock.LockGroup;
import antan.itemlock.lock.LockHolder;
import antan.itemlock.lock.LockService;
import antan.itemlock.lock.LockTargets;
import antan.itemlock.lock.PlayerLocks;
import antan.itemlock.message.Messages;
import antan.itemlock.permission.PermissionService;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

public final class ItemLockCommand {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm 'UTC'").withZone(ZoneOffset.UTC);
    private static final SimpleCommandExceptionType NOT_READY = new SimpleCommandExceptionType(Messages.NOT_READY.get());
    private static final SimpleCommandExceptionType NO_PLAYER = new SimpleCommandExceptionType(Messages.NO_PLAYER.get());
    private static final DynamicCommandExceptionType INVALID_ITEM = new DynamicCommandExceptionType(value -> Messages.INVALID_ITEM.get(value));

    private static final SuggestionProvider<CommandSourceStack> ALL_ITEMS =
            (context, builder) -> SharedSuggestionProvider.suggestResource(BuiltInRegistries.ITEM.keySet(), builder);
    private static final SuggestionProvider<CommandSourceStack> GLOBAL_ITEMS =
            (context, builder) -> SharedSuggestionProvider.suggestResource(
                    ItemLock.locks().map(service -> service.snapshot().global().keySet()).orElse(java.util.Set.of()), builder);

    private ItemLockCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("itemlock")
                .then(Commands.literal("global")
                        .requires(PermissionService::canView)
                        .then(Commands.literal("lock")
                                .requires(PermissionService::canManage)
                                .then(Commands.argument("item", ResourceLocationArgument.id())
                                        .suggests(ALL_ITEMS)
                                        .executes(context -> lockGlobal(context, null))
                                        .then(Commands.argument("options", StringArgumentType.greedyString())
                                                .executes(context -> lockGlobal(context, StringArgumentType.getString(context, "options"))))))
                        .then(Commands.literal("unlock")
                                .requires(PermissionService::canManage)
                                .then(Commands.argument("item", ResourceLocationArgument.id())
                                        .suggests(GLOBAL_ITEMS)
                                        .executes(ItemLockCommand::unlockGlobal)))
                        .then(Commands.literal("list")
                                .executes(ItemLockCommand::listGlobal)))
                .then(Commands.literal("player")
                        .requires(PermissionService::canView)
                        .then(Commands.literal("lock")
                                .requires(PermissionService::canManage)
                                .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                        .then(Commands.argument("item", ResourceLocationArgument.id())
                                                .suggests(ALL_ITEMS)
                                                .executes(context -> lockPlayer(context, null))
                                                .then(Commands.argument("options", StringArgumentType.greedyString())
                                                        .executes(context -> lockPlayer(context, StringArgumentType.getString(context, "options")))))))
                        .then(Commands.literal("unlock")
                                .requires(PermissionService::canManage)
                                .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                        .then(Commands.argument("item", ResourceLocationArgument.id())
                                                .suggests(ALL_ITEMS)
                                                .executes(ItemLockCommand::unlockPlayer))))
                        .then(Commands.literal("list")
                                .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                        .executes(ItemLockCommand::listPlayer))))
                .then(MenuCommands.menu())
                .then(RecoveryCommands.confiscated())
                .then(RecoveryCommands.history())
                .then(RecoveryCommands.claim())
                .then(Commands.literal("check")
                        .requires(PermissionService::canView)
                        .then(Commands.argument("item", ResourceLocationArgument.id())
                                .suggests(ALL_ITEMS)
                                .executes(ItemLockCommand::check)))
                .then(Commands.literal("list")
                        .requires(PermissionService::canView)
                        .executes(ItemLockCommand::listAll))
                .then(Commands.literal("reload")
                        .requires(PermissionService::canManage)
                        .executes(ItemLockCommand::reload));
        GroupCommands.register(root);
        dispatcher.register(root);
        AdvancedCommands.register(dispatcher);
    }

    private static int lockGlobal(CommandContext<CommandSourceStack> context, String options) throws CommandSyntaxException {
        return LockActions.lock(context.getSource(), LockHolder.GLOBAL, item(context), LockOptions.parse(options));
    }

    private static int unlockGlobal(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return LockActions.unlock(context.getSource(), LockHolder.GLOBAL, item(context));
    }

    private static int listGlobal(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        List<ItemLockEntry> entries = activeEntries(service().snapshot().global().values());
        CommandSourceStack source = context.getSource();
        if (entries.isEmpty()) {
            source.sendSuccess(Messages.GLOBAL_EMPTY::get, false);
            return 0;
        }
        source.sendSuccess(() -> Messages.GLOBAL_HEADER.get(entries.size()), false);
        entries.forEach(entry -> source.sendSuccess(() -> describe(entry), false));
        return entries.size();
    }

    private static int lockPlayer(CommandContext<CommandSourceStack> context, String options) throws CommandSyntaxException {
        return LockActions.lockPlayers(context.getSource(), profiles(context), item(context), LockOptions.parse(options));
    }

    private static int unlockPlayer(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return LockActions.unlockPlayers(context.getSource(), profiles(context), item(context));
    }

    private static int listPlayer(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        LockService service = service();
        CommandSourceStack source = context.getSource();
        int total = 0;
        for (GameProfile profile : profiles(context)) {
            PlayerLocks locks = service.snapshot().players().get(profile.getId());
            List<ItemLockEntry> entries = locks == null ? List.of() : activeEntries(locks.locks().values());
            if (entries.isEmpty()) {
                source.sendSuccess(() -> Messages.PLAYER_EMPTY.get(profile.getName()), false);
                continue;
            }
            source.sendSuccess(() -> Messages.PLAYER_HEADER.get(profile.getName(), entries.size()), false);
            entries.forEach(entry -> source.sendSuccess(() -> describe(entry), false));
            total += entries.size();
        }
        return total;
    }

    private static int check(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        LockService service = service();
        ResourceLocation item = item(context);
        CommandSourceStack source = context.getSource();
        Instant now = Instant.now();
        ItemLockEntry global = service.lookup(service.snapshot().global(), BuiltInRegistries.ITEM.get(item)).orElse(null);
        if (global != null && !global.isExpired(now)) {
            source.sendSuccess(() -> Messages.CHECK_GLOBAL.get(item.toString()), false);
            source.sendSuccess(() -> describe(global), false);
        } else {
            source.sendSuccess(() -> Messages.CHECK_NOT_GLOBAL.get(item.toString()), false);
        }
        List<String> names = service.snapshot().players().entrySet().stream()
                .filter(player -> {
                    ItemLockEntry entry = service.lookup(player.getValue().locks(), BuiltInRegistries.ITEM.get(item)).orElse(null);
                    return entry != null && !entry.isExpired(now);
                })
                .map(player -> playerName(player.getKey(), player.getValue()))
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
        if (names.isEmpty()) {
            source.sendSuccess(() -> Messages.CHECK_NO_PLAYERS.get(item.toString()), false);
        } else {
            source.sendSuccess(() -> Messages.CHECK_PLAYERS.get(String.join(", ", names)), false);
        }
        String groups = service.snapshot().groups().values().stream()
                .filter(group -> service.lookup(group.locks(), BuiltInRegistries.ITEM.get(item)).isPresent())
                .map(LockGroup::name)
                .sorted()
                .collect(Collectors.joining(", "));
        if (!groups.isEmpty()) {
            source.sendSuccess(() -> Messages.CHECK_GROUPS.get(groups), false);
        }
        return names.size() + (global != null && !global.isExpired(now) ? 1 : 0);
    }

    private static int listAll(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        LockService service = service();
        CommandSourceStack source = context.getSource();
        List<ItemLockEntry> global = activeEntries(service.snapshot().global().values());
        Map<UUID, PlayerLocks> players = service.snapshot().players();
        List<Map.Entry<UUID, PlayerLocks>> sortedPlayers = players.entrySet().stream()
                .filter(player -> !activeEntries(player.getValue().locks().values()).isEmpty())
                .sorted(Comparator.comparing(player -> playerName(player.getKey(), player.getValue()), String.CASE_INSENSITIVE_ORDER))
                .toList();
        if (global.isEmpty() && sortedPlayers.isEmpty()) {
            source.sendSuccess(Messages.LIST_EMPTY::get, false);
            return 0;
        }
        source.sendSuccess(Messages.LIST_HEADER::get, false);
        int total = global.size();
        if (!global.isEmpty()) {
            source.sendSuccess(() -> Messages.GLOBAL_HEADER.get(global.size()), false);
            global.forEach(entry -> source.sendSuccess(() -> describe(entry), false));
        }
        for (Map.Entry<UUID, PlayerLocks> player : sortedPlayers) {
            List<ItemLockEntry> entries = activeEntries(player.getValue().locks().values());
            String name = playerName(player.getKey(), player.getValue());
            source.sendSuccess(() -> Messages.PLAYER_HEADER.get(name, entries.size()), false);
            entries.forEach(entry -> source.sendSuccess(() -> describe(entry), false));
            total += entries.size();
        }
        return total;
    }

    private static int reload(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (ItemLock.configManager().load()) {
            source.sendSuccess(Messages.RELOAD_SUCCESS::get, true);
            return 1;
        }
        source.sendFailure(Messages.RELOAD_FAILURE.get());
        return 0;
    }

    static LockService service() throws CommandSyntaxException {
        return ItemLock.locks().orElseThrow(NOT_READY::create);
    }

    private static ResourceLocation item(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ResourceLocation id = ResourceLocationArgument.getId(context, "item");
        if (!BuiltInRegistries.ITEM.containsKey(id) || id.equals(BuiltInRegistries.ITEM.getDefaultKey())) {
            throw INVALID_ITEM.create(id.toString());
        }
        return id;
    }


    static Collection<GameProfile> profiles(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<GameProfile> profiles = GameProfileArgument.getGameProfiles(context, "player");
        if (profiles.isEmpty()) {
            throw NO_PLAYER.create();
        }
        return profiles;
    }

    static LockActor actor(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        return player == null ? LockActor.CONSOLE : new LockActor(player.getUUID(), player.getGameProfile().getName());
    }

    private static List<ItemLockEntry> activeEntries(Collection<ItemLockEntry> entries) {
        Instant now = Instant.now();
        return entries.stream()
                .filter(entry -> !entry.isExpired(now))
                .sorted(Comparator.comparing(ItemLockEntry::item))
                .collect(Collectors.toList());
    }

    static Component describe(ItemLockEntry entry) {
        Component expiry = entry.expiresAt() == null
                ? Messages.ENTRY_PERMANENT.get()
                : Messages.ENTRY_EXPIRES.get(TIME.format(entry.expiresAt()));
        if (entry.condition() != null) {
            expiry = Component.empty().append(expiry).append(", ").append(Messages.ENTRY_CONDITION.get(entry.condition().serialize()));
        }
        if (!entry.actions().isEmpty()) {
            expiry = Component.empty().append(expiry).append(", ").append(Messages.ENTRY_ACTIONS.get(entry.actionList()));
        }
        if (entry.reason() != null) {
            expiry = Component.empty().append(expiry).append(", ").append(Messages.REASON.get(entry.reason()));
        }
        return Messages.ENTRY.get(LockTargets.display(entry.item()), entry.creator().name(), expiry);
    }

    private static String playerName(UUID uuid, PlayerLocks locks) {
        return locks.lastKnownName() == null ? uuid.toString() : locks.lastKnownName();
    }

    static int saveFailed(CommandSourceStack source, IOException exception) {
        ItemLock.LOGGER.error("Could not save lock data", exception);
        source.sendFailure(Messages.SAVE_FAILED.get());
        return 0;
    }
}
