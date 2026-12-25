package antan.itemlock.command;

import antan.itemlock.ItemLock;
import antan.itemlock.enforcement.ItemLockEnforcer;
import antan.itemlock.message.Messages;
import antan.itemlock.permission.PermissionService;
import antan.itemlock.recovery.RecoveryService;
import antan.itemlock.storage.ConfiscationStore;
import antan.itemlock.storage.ConfiscationStore.ConfiscatedItem;
import antan.itemlock.storage.HistoryLog;
import antan.itemlock.storage.RecordFilter;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

public final class RecoveryCommands {
    private static final int HISTORY_LIMIT = 15;
    private static final int SUGGESTION_LIMIT = 100;
    private static final SimpleCommandExceptionType NOT_READY = new SimpleCommandExceptionType(Messages.NOT_READY.get());
    private static final SimpleCommandExceptionType NO_PLAYER = new SimpleCommandExceptionType(Messages.NO_PLAYER.get());
    private static final SuggestionProvider<CommandSourceStack> IDS = (context, builder) -> SharedSuggestionProvider.suggest(
            ItemLock.confiscations().map(store -> store.items().stream().limit(SUGGESTION_LIMIT).map(RecoveryCommands::shortId).toList())
                    .orElse(List.of()),
            builder);

    private RecoveryCommands() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> confiscated() {
        return Commands.literal("confiscated")
                .requires(PermissionService::canView)
                .then(Commands.literal("search")
                        .then(Commands.argument("filter", StringArgumentType.greedyString())
                                .executes(RecoveryCommands::search)))
                .then(Commands.literal("list")
                        .then(Commands.argument("player", GameProfileArgument.gameProfile())
                                .executes(RecoveryCommands::list)))
                .then(Commands.literal("restore")
                        .requires(PermissionService::canManage)
                        .then(Commands.argument("id", StringArgumentType.word())
                                .suggests(IDS)
                                .executes(RecoveryCommands::restore)))
                .then(Commands.literal("take")
                        .requires(PermissionService::canManage)
                        .then(Commands.argument("id", StringArgumentType.word())
                                .suggests(IDS)
                                .executes(RecoveryCommands::take)))
                .then(Commands.literal("destroy")
                        .requires(PermissionService::canManage)
                        .then(Commands.argument("id", StringArgumentType.word())
                                .suggests(IDS)
                                .executes(context -> askConfirmation(context))
                                .then(Commands.literal("confirm")
                                        .executes(RecoveryCommands::destroy))));
    }

    public static LiteralArgumentBuilder<CommandSourceStack> claim() {
        return Commands.literal("claim")
                .requires(PermissionService::canClaim)
                .executes(RecoveryCommands::runClaim);
    }

    public static LiteralArgumentBuilder<CommandSourceStack> history() {
        return Commands.literal("history")
                .requires(PermissionService::canView)
                .then(Commands.literal("search")
                        .then(Commands.argument("filter", StringArgumentType.greedyString())
                                .executes(RecoveryCommands::searchHistory)))
                .then(Commands.argument("player", GameProfileArgument.gameProfile())
                        .executes(RecoveryCommands::showHistory));
    }

    private static int list(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ConfiscationStore store = store();
        CommandSourceStack source = context.getSource();
        int total = 0;
        for (GameProfile profile : profiles(context)) {
            List<ConfiscatedItem> items = store.items().stream()
                    .filter(item -> item.owner().equals(profile.getId().toString()))
                    .toList();
            if (items.isEmpty()) {
                source.sendSuccess(() -> Messages.CONF_EMPTY.get(profile.getName()), false);
                continue;
            }
            source.sendSuccess(() -> Messages.CONF_HEADER.get(profile.getName(), items.size()), false);
            items.forEach(item -> source.sendSuccess(() -> Messages.CONF_ENTRY.get(
                    shortId(item), item.item(), item.count(), item.scope().toLowerCase(Locale.ROOT), shortTime(item.confiscatedAt())), false));
            total += items.size();
        }
        return total;
    }

    private static int search(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        RecordFilter filter = RecordFilter.parse(StringArgumentType.getString(context, "filter"));
        List<ConfiscatedItem> items = store().items().stream()
                .filter(item -> filter.matches(item.ownerName(), item.item(), item.confiscatedAt()))
                .toList();
        source.sendSuccess(() -> Messages.SEARCH_RESULTS.get(items.size()), false);
        items.subList(Math.max(0, items.size() - HISTORY_LIMIT), items.size())
                .forEach(item -> source.sendSuccess(() -> Messages.CONF_FOUND.get(
                        shortId(item), item.item(), item.count(), item.ownerName(), shortTime(item.confiscatedAt())), false));
        return items.size();
    }

    private static int searchHistory(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        HistoryLog log = ItemLock.history().orElseThrow(NOT_READY::create);
        RecordFilter filter = RecordFilter.parse(StringArgumentType.getString(context, "filter"));
        List<HistoryLog.Event> events = log.newestFirst().stream()
                .filter(event -> filter.matches(event.playerName(), event.item(), event.time()))
                .toList();
        source.sendSuccess(() -> Messages.SEARCH_RESULTS.get(events.size()), false);
        events.stream().limit(HISTORY_LIMIT).forEach(event -> source.sendSuccess(() -> Messages.HISTORY_ENTRY.get(
                shortTime(event.time()), event.type(), event.item() == null ? "-" : event.item(), event.count(),
                event.playerName() == null ? "" : "(" + event.playerName() + ")"), false));
        return events.size();
    }

    private static int runClaim(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        if (!ItemLock.configManager().config().confiscation.allowClaim) {
            source.sendFailure(Messages.CONF_DISABLED.get());
            return 0;
        }
        int claimed = RecoveryService.claim(player);
        int left = RecoveryService.claimable(player).size();
        source.sendSuccess(() -> claimed == 0 && left == 0 ? Messages.CLAIM_NOTHING.get() : Messages.CLAIM_DONE.get(claimed, left), false);
        return claimed;
    }

    private static int askConfirmation(CommandContext<CommandSourceStack> context) {
        String id = StringArgumentType.getString(context, "id");
        context.getSource().sendSuccess(() -> Messages.CONF_CONFIRM.get(id), false);
        return 0;
    }

    private static int restore(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        if (!recoveryEnabled(source)) {
            return 0;
        }
        ConfiscationStore store = store();
        Optional<ConfiscatedItem> record = find(source, store, StringArgumentType.getString(context, "id"));
        if (record.isEmpty()) {
            return 0;
        }
        ConfiscatedItem item = record.get();
        Optional<ItemStack> stack = parse(source, item);
        if (stack.isEmpty()) {
            return 0;
        }
        ServerPlayer target = source.getServer().getPlayerList().getPlayer(UUID.fromString(item.owner()));
        if (target == null) {
            source.sendFailure(Messages.CONF_OWNER_OFFLINE.get(item.ownerName()));
            return 0;
        }
        if (ItemLockEnforcer.match(target, stack.get()).isPresent()) {
            source.sendFailure(Messages.CONF_STILL_LOCKED.get(item.item()));
            return 0;
        }
        if (target.getInventory().getFreeSlot() < 0) {
            source.sendFailure(Messages.CONF_NO_SPACE.get());
            return 0;
        }
        if (!delete(source, store, item)) {
            return 0;
        }
        target.getInventory().add(stack.get());
        record(HistoryLog.Type.RESTORED, item, source, "");
        source.sendSuccess(() -> Messages.CONF_RESTORED.get(item.item(), item.count(), item.ownerName()), true);
        return 1;
    }

    private static int take(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        if (!recoveryEnabled(source)) {
            return 0;
        }
        ServerPlayer admin = source.getPlayer();
        if (admin == null) {
            source.sendFailure(Messages.CONF_PLAYER_ONLY.get());
            return 0;
        }
        ConfiscationStore store = store();
        Optional<ConfiscatedItem> record = find(source, store, StringArgumentType.getString(context, "id"));
        if (record.isEmpty()) {
            return 0;
        }
        ConfiscatedItem item = record.get();
        Optional<ItemStack> stack = parse(source, item);
        if (stack.isEmpty()) {
            return 0;
        }
        if (ItemLockEnforcer.match(admin, stack.get()).isPresent()) {
            source.sendFailure(Messages.CONF_STILL_LOCKED.get(item.item()));
            return 0;
        }
        if (admin.getInventory().getFreeSlot() < 0) {
            source.sendFailure(Messages.CONF_NO_SPACE.get());
            return 0;
        }
        if (!delete(source, store, item)) {
            return 0;
        }
        admin.getInventory().add(stack.get());
        record(HistoryLog.Type.TAKEN, item, source, "");
        source.sendSuccess(() -> Messages.CONF_TAKEN.get(item.item(), item.count()), true);
        return 1;
    }

    private static int destroy(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ConfiscationStore store = store();
        Optional<ConfiscatedItem> record = find(source, store, StringArgumentType.getString(context, "id"));
        if (record.isEmpty() || !delete(source, store, record.get())) {
            return 0;
        }
        ConfiscatedItem item = record.get();
        record(HistoryLog.Type.DESTROYED, item, source, "");
        source.sendSuccess(() -> Messages.CONF_DESTROYED.get(item.item(), item.count()), true);
        return 1;
    }

    private static int showHistory(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        HistoryLog log = ItemLock.history().orElseThrow(NOT_READY::create);
        CommandSourceStack source = context.getSource();
        int total = 0;
        for (GameProfile profile : profiles(context)) {
            List<HistoryLog.Event> events = log.recent(profile.getId().toString(), HISTORY_LIMIT);
            if (events.isEmpty()) {
                source.sendSuccess(() -> Messages.HISTORY_EMPTY.get(profile.getName()), false);
                continue;
            }
            source.sendSuccess(() -> Messages.HISTORY_HEADER.get(profile.getName()), false);
            events.forEach(event -> source.sendSuccess(() -> Messages.HISTORY_ENTRY.get(
                    shortTime(event.time()), event.type(), event.item() == null ? "-" : event.item(), event.count(),
                    event.actor() == null ? "" : "(" + event.actor() + ")"), false));
            total += events.size();
        }
        return total;
    }

    private static boolean recoveryEnabled(CommandSourceStack source) {
        if (ItemLock.configManager().config().confiscation.allowRestore) {
            return true;
        }
        source.sendFailure(Messages.CONF_DISABLED.get());
        return false;
    }

    private static Optional<ConfiscatedItem> find(CommandSourceStack source, ConfiscationStore store, String id) {
        String prefix = id.toLowerCase(Locale.ROOT);
        List<ConfiscatedItem> matches = store.items().stream()
                .filter(item -> item.id().toLowerCase(Locale.ROOT).startsWith(prefix))
                .limit(2)
                .toList();
        if (matches.isEmpty()) {
            source.sendFailure(Messages.CONF_NOT_FOUND.get(id));
            return Optional.empty();
        }
        if (matches.size() > 1) {
            source.sendFailure(Messages.CONF_AMBIGUOUS.get(id));
            return Optional.empty();
        }
        return Optional.of(matches.get(0));
    }

    private static Optional<ItemStack> parse(CommandSourceStack source, ConfiscatedItem item) {
        Optional<ItemStack> stack = RecoveryService.parse(source.registryAccess(), item);
        if (stack.isEmpty()) {
            source.sendFailure(Messages.CONF_CORRUPT.get());
        }
        return stack;
    }

    private static boolean delete(CommandSourceStack source, ConfiscationStore store, ConfiscatedItem item) {
        if (!store.writable()) {
            source.sendFailure(Messages.SAVE_FAILED.get());
            return false;
        }
        store.remove(item);
        return true;
    }

    private static void record(HistoryLog.Type type, ConfiscatedItem item, CommandSourceStack source, String detail) {
        ItemLock.recordHistory(List.of(HistoryLog.Event.of(
                type, item.owner(), item.ownerName(), item.item(), item.count(), source.getTextName(), item.scope(), detail)));
    }

    private static ConfiscationStore store() throws CommandSyntaxException {
        return ItemLock.confiscations().orElseThrow(NOT_READY::create);
    }

    private static Collection<GameProfile> profiles(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<GameProfile> profiles = GameProfileArgument.getGameProfiles(context, "player");
        if (profiles.isEmpty()) {
            throw NO_PLAYER.create();
        }
        return profiles;
    }

    private static String shortId(ConfiscatedItem item) {
        return item.id().substring(0, Math.min(8, item.id().length()));
    }

    private static String shortTime(String iso) {
        if (iso == null || iso.length() < 16) {
            return String.valueOf(iso);
        }
        return iso.substring(0, 10) + " " + iso.substring(11, 16) + " UTC";
    }
}
