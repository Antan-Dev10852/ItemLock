package antan.itemlock.command;

import antan.itemlock.ItemLock;
import antan.itemlock.enforcement.InventoryScanner;
import antan.itemlock.enforcement.ItemLockEnforcer;
import antan.itemlock.lock.ItemLockEntry;
import antan.itemlock.lock.LockCondition;
import antan.itemlock.lock.LockGroup;
import antan.itemlock.lock.LockHolder;
import antan.itemlock.lock.LockMatch;
import antan.itemlock.lock.LockScope;
import antan.itemlock.lock.LockService;
import antan.itemlock.lock.LockTargets;
import antan.itemlock.message.Messages;
import antan.itemlock.permission.PermissionService;
import antan.itemlock.storage.HistoryLog;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

final class GroupCommands {
    private static final SuggestionProvider<CommandSourceStack> GROUPS = (context, builder) -> SharedSuggestionProvider.suggest(
            ItemLock.locks().map(service -> service.snapshot().groups().keySet()).orElse(java.util.Set.of()), builder);
    private static final SuggestionProvider<CommandSourceStack> ITEMS = (context, builder) ->
            SharedSuggestionProvider.suggestResource(BuiltInRegistries.ITEM.keySet(), builder);

    private interface HolderSource {
        List<LockHolder> get(CommandContext<CommandSourceStack> context) throws CommandSyntaxException;
    }

    private GroupCommands() {
    }

    static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        HolderSource global = context -> List.of(LockHolder.GLOBAL);
        HolderSource players = context -> ItemLockCommand.profiles(context).stream()
                .map(profile -> LockHolder.player(profile.getId(), profile.getName()))
                .toList();
        HolderSource group = context -> List.of(LockHolder.group(existing(context)));

        root.then(Commands.literal("global").requires(PermissionService::canView)
                .then(add(target(true, global)))
                .then(remove(target(false, global))));
        root.then(Commands.literal("player").requires(PermissionService::canView)
                .then(add(Commands.argument("player", GameProfileArgument.gameProfile()).then(target(true, players))))
                .then(remove(Commands.argument("player", GameProfileArgument.gameProfile()).then(target(false, players)))));
        root.then(Commands.literal("group").requires(PermissionService::canView)
                .then(Commands.literal("list").executes(GroupCommands::list))
                .then(Commands.literal("info").then(name().executes(GroupCommands::info)))
                .then(Commands.literal("create").requires(PermissionService::canManage)
                        .then(Commands.argument("group", StringArgumentType.word())
                                .executes(context -> edit(context, true))))
                .then(Commands.literal("delete").requires(PermissionService::canManage)
                        .then(name().executes(context -> edit(context, false))))
                .then(add(name().then(target(true, group))))
                .then(remove(name().then(target(false, group))))
                .then(Commands.literal("assign").requires(PermissionService::canManage)
                        .then(name().then(Commands.argument("player", GameProfileArgument.gameProfile())
                                .executes(context -> member(context, true)))))
                .then(Commands.literal("unassign").requires(PermissionService::canManage)
                        .then(name().then(Commands.argument("player", GameProfileArgument.gameProfile())
                                .executes(context -> member(context, false))))));
        root.then(Commands.literal("preview").requires(PermissionService::canManage)
                .then(Commands.literal("global").then(previewTarget(global)))
                .then(Commands.literal("player")
                        .then(Commands.argument("player", GameProfileArgument.gameProfile()).then(previewTarget(players))))
                .then(Commands.literal("group").then(name().then(previewTarget(group)))));
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> name() {
        return Commands.argument("group", StringArgumentType.word()).suggests(GROUPS);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> add(ArgumentBuilder<CommandSourceStack, ?> next) {
        return Commands.literal("add").requires(PermissionService::canManage).then(next);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> remove(ArgumentBuilder<CommandSourceStack, ?> next) {
        return Commands.literal("remove").requires(PermissionService::canManage).then(next);
    }

    private static ArgumentBuilder<CommandSourceStack, ?> target(boolean add, HolderSource holders) {
        return Commands.argument("spec", StringArgumentType.greedyString())
                .suggests(ITEMS)
                .executes(context -> {
                    String[] parts = StringArgumentType.getString(context, "spec").trim().split("\\s+", 2);
                    CommandSourceStack source = context.getSource();
                    List<LockHolder> selected = holders.get(context);
                    ResourceLocation key = add ? TargetParser.parse(parts[0], source.registryAccess())
                            : existingKey(selected, parts[0], source);
                    LockOptions options = add ? LockOptions.parse(parts.length > 1 ? parts[1] : null) : LockOptions.NONE;
                    int changed = 0;
                    for (LockHolder holder : selected) {
                        changed += add ? LockActions.lock(source, holder, key, options) : LockActions.unlock(source, holder, key);
                    }
                    return changed;
                });
    }

    private static ResourceLocation existingKey(List<LockHolder> holders, String spec, CommandSourceStack source)
            throws CommandSyntaxException {
        LockService service = ItemLockCommand.service();
        for (LockHolder holder : holders) {
            for (ResourceLocation key : service.entries(holder).keySet()) {
                if (LockTargets.spec(key).equals(spec)) {
                    return key;
                }
            }
        }
        return TargetParser.parse(spec, source.registryAccess());
    }

    private static ArgumentBuilder<CommandSourceStack, ?> previewTarget(HolderSource holders) {
        return Commands.argument("spec", StringArgumentType.greedyString())
                .suggests(ITEMS)
                .executes(context -> preview(context, holders));
    }

    private static int preview(CommandContext<CommandSourceStack> context, HolderSource source) throws CommandSyntaxException {
        CommandSourceStack sender = context.getSource();
        LockService service = ItemLockCommand.service();
        String[] parts = StringArgumentType.getString(context, "spec").trim().split("\\s+", 2);
        ResourceLocation key = TargetParser.parse(parts[0], sender.registryAccess());
        LockOptions options = LockOptions.parse(parts.length > 1 ? parts[1] : null);
        if (LockTargets.isException(key)) {
            sender.sendFailure(Messages.INVALID_TARGET.get(parts[0]));
            return 0;
        }
        List<LockHolder> holders = source.get(context);
        ItemLockEntry entry = new ItemLockEntry(key, ItemLockCommand.actor(sender), Instant.now(), options.expiresAt(),
                options.condition(), options.actions(), options.reason());
        int affected = 0;
        for (ServerPlayer player : sender.getServer().getPlayerList().getPlayers()) {
            if (holders.stream().noneMatch(holder -> covers(service, holder, player.getUUID()))) {
                continue;
            }
            int count = InventoryScanner.preview(player, stack -> previewMatch(player, stack, entry, holders.get(0)));
            if (count > 0) {
                affected++;
                sender.sendSuccess(() -> Messages.PREVIEW_PLAYER.get(player.getGameProfile().getName(), count), false);
            }
        }
        int total = affected;
        Messages.Msg summary = options.actions().isEmpty() ? Messages.PREVIEW_REMOVE : Messages.PREVIEW_RESTRICT;
        sender.sendSuccess(() -> summary.get(LockTargets.display(key), total), false);
        return affected;
    }

    private static boolean covers(LockService service, LockHolder holder, UUID player) {
        return switch (holder.scope()) {
            case GLOBAL -> true;
            case PLAYER -> holder.uuid().equals(player);
            case GROUP -> {
                LockGroup group = service.snapshot().groups().get(holder.name());
                yield group != null && group.members().containsKey(player);
            }
        };
    }

    private static Optional<LockMatch> previewMatch(ServerPlayer player, ItemStack stack, ItemLockEntry entry,
                                                    LockHolder holder) {
        LockCondition condition = entry.condition();
        if (stack.isEmpty() || !LockTargets.matches(entry.item(), stack)
                || (condition != null && !condition.lockApplies(player))
                || ItemLockEnforcer.match(player, stack).isPresent()) {
            return Optional.empty();
        }
        LockScope scope = holder.scope();
        return Optional.of(new LockMatch(scope, entry, holder.name()));
    }

    private static String existing(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "group");
        if (!ItemLockCommand.service().snapshot().groups().containsKey(name)) {
            throw new com.mojang.brigadier.exceptions.SimpleCommandExceptionType(Messages.GROUP_MISSING.get(name)).create();
        }
        return name;
    }

    private static int edit(CommandContext<CommandSourceStack> context, boolean create) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        LockService service = ItemLockCommand.service();
        if (!ItemLock.configManager().config().advanced.groups) {
            source.sendFailure(Messages.FEATURE_DISABLED.get("lock groups"));
            return 0;
        }
        String name = StringArgumentType.getString(context, "group");
        try {
            if (!(create ? service.createGroup(name) : service.deleteGroup(name))) {
                source.sendFailure((create ? Messages.GROUP_INVALID : Messages.GROUP_MISSING).get(name));
                return 0;
            }
        } catch (IOException exception) {
            return ItemLockCommand.saveFailed(source, exception);
        }
        source.sendSuccess(() -> (create ? Messages.GROUP_CREATED : Messages.GROUP_DELETED).get(name), true);
        record(source, null, null, (create ? "created " : "deleted ") + name);
        return 1;
    }

    private static int member(CommandContext<CommandSourceStack> context, boolean assign) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        LockService service = ItemLockCommand.service();
        String name = existing(context);
        int changed = 0;
        for (GameProfile profile : ItemLockCommand.profiles(context)) {
            try {
                boolean done = assign ? service.assign(name, profile.getId(), profile.getName())
                        : service.unassign(name, profile.getId());
                if (done) {
                    changed++;
                    source.sendSuccess(() -> (assign ? Messages.GROUP_ASSIGNED : Messages.GROUP_UNASSIGNED)
                            .get(profile.getName(), name), true);
                    record(source, profile.getId().toString(), profile.getName(), (assign ? "joined " : "left ") + name);
                } else {
                    source.sendFailure(Messages.GROUP_UNCHANGED.get(profile.getName(), name));
                }
            } catch (IOException exception) {
                return ItemLockCommand.saveFailed(source, exception);
            }
        }
        if (assign && changed > 0) {
            InventoryScanner.scanAll(source.getServer());
        }
        return changed;
    }

    private static int list(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        List<LockGroup> groups = ItemLockCommand.service().snapshot().groups().values().stream()
                .sorted(Comparator.comparing(LockGroup::name))
                .toList();
        if (groups.isEmpty()) {
            source.sendSuccess(Messages.GROUP_NONE::get, false);
            return 0;
        }
        groups.forEach(group -> source.sendSuccess(
                () -> Messages.GROUP_SUMMARY.get(group.name(), group.locks().size(), group.members().size()), false));
        return groups.size();
    }

    private static int info(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        LockGroup group = ItemLockCommand.service().snapshot().groups().get(existing(context));
        source.sendSuccess(() -> Messages.GROUP_SUMMARY.get(group.name(), group.locks().size(), group.members().size()), false);
        group.locks().values().stream()
                .sorted(Comparator.comparing(ItemLockEntry::item))
                .forEach(entry -> source.sendSuccess(() -> ItemLockCommand.describe(entry), false));
        if (!group.members().isEmpty()) {
            String members = String.join(", ", group.members().values().stream().sorted(String.CASE_INSENSITIVE_ORDER).toList());
            source.sendSuccess(() -> Messages.GROUP_MEMBERS.get(members), false);
        }
        return 1;
    }

    private static void record(CommandSourceStack source, String player, String playerName, String detail) {
        ItemLock.recordHistory(List.of(HistoryLog.Event.of(HistoryLog.Type.GROUP_CHANGED, player, playerName, null, 0,
                ItemLockCommand.actor(source).name(), "GROUP", detail)));
    }
}
