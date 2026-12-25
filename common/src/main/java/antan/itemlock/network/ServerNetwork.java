package antan.itemlock.network;

import antan.itemlock.ItemLock;
import antan.itemlock.lock.LockTargets;
import antan.itemlock.lock.KnownPlayers;
import antan.itemlock.lock.LockGroup;
import antan.itemlock.permission.PermissionService;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

public final class ServerNetwork {
    public static final int PROTOCOL = 2;

    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
    private static final Pattern SHORT_ID = Pattern.compile("[0-9a-fA-F-]{1,36}");
    private static final Set<UUID> MODDED = ConcurrentHashMap.newKeySet();

    private ServerNetwork() {
    }

    public static void onHello(ServerPlayer player, HelloPayload payload) {
        if (payload.protocol() == PROTOCOL) {
            MODDED.add(player.getUUID());
        }
    }

    public static void onDisconnect(ServerPlayer player) {
        MODDED.remove(player.getUUID());
    }

    public static void clear() {
        MODDED.clear();
    }

    public static boolean hasClientUi(ServerPlayer player) {
        return MODDED.contains(player.getUUID()) && ItemLock.configManager().config().general.preferClientGui;
    }

    public static void open(ServerPlayer player, int view, String arg, String query) {
        boolean manage = PermissionService.canManage(player.createCommandSourceStack());
        ItemLock.platform().sendToClient(player, new OpenScreenPayload(manage, view, arg, query));
    }

    public static void onRequestView(ServerPlayer player, RequestViewPayload payload) {
        if (MODDED.contains(player.getUUID()) && PermissionService.canView(player.createCommandSourceStack())) {
            sendView(player, payload);
        }
    }

    public static void onAction(ServerPlayer player, ActionPayload payload) {
        if (!MODDED.contains(player.getUUID()) || !PermissionService.canManage(player.createCommandSourceStack())) {
            return;
        }
        buildCommand(player.server, payload).ifPresent(command ->
                player.server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), command));
        sendView(player, payload.refresh());
    }

    private static void sendView(ServerPlayer player, RequestViewPayload request) {
        boolean manage = PermissionService.canManage(player.createCommandSourceStack());
        List<ViewRow> rows = ViewBuilder.build(player, request.view(), request.arg(), request.filter());
        int pages = Math.max(1, (rows.size() + ViewPayload.PAGE_ROWS - 1) / ViewPayload.PAGE_ROWS);
        int page = Math.clamp(request.page(), 0, pages - 1);
        int from = page * ViewPayload.PAGE_ROWS;
        List<ViewRow> visible = List.copyOf(rows.subList(from, Math.min(from + ViewPayload.PAGE_ROWS, rows.size())));
        RequestViewPayload shown = new RequestViewPayload(request.view(), request.arg(), request.filter(), page);
        ItemLock.platform().sendToClient(player, new ViewPayload(shown, manage, pages, visible));
    }

    private static Optional<String> buildCommand(MinecraftServer server, ActionPayload payload) {
        return switch (payload.action()) {
            case ViewIds.ADD -> scope(server, payload.first()).flatMap(scope ->
                    text(payload.second()).map(spec -> "itemlock " + scope + " add " + spec));
            case ViewIds.REMOVE -> scope(server, payload.first()).flatMap(scope ->
                    Optional.ofNullable(ResourceLocation.tryParse(payload.second()))
                            .map(key -> "itemlock " + scope + " remove " + LockTargets.spec(key)));
            case ViewIds.PREVIEW -> scope(server, payload.first()).flatMap(scope ->
                    text(payload.second()).map(spec -> "itemlock preview " + scope + " " + spec));
            case ViewIds.RESTORE -> id(payload.first()).map(id -> "itemlock confiscated restore " + id);
            case ViewIds.TAKE -> id(payload.first()).map(id -> "itemlock confiscated take " + id);
            case ViewIds.DESTROY -> id(payload.first()).map(id -> "itemlock confiscated destroy " + id + " confirm");
            case ViewIds.ASSIGN_MEMBER -> group(payload.first()).flatMap(group ->
                    name(server, payload.second()).map(name -> "itemlock group assign " + group + " " + name));
            case ViewIds.UNASSIGN_MEMBER -> group(payload.first()).flatMap(group ->
                    name(server, payload.second()).map(name -> "itemlock group unassign " + group + " " + name));
            case ViewIds.GROUP_CREATE -> group(payload.first()).map(group -> "itemlock group create " + group);
            case ViewIds.GROUP_DELETE -> group(payload.first()).map(group -> "itemlock group delete " + group);
            default -> Optional.empty();
        };
    }

    private static Optional<String> scope(MinecraftServer server, String text) {
        if (text.equals("global")) {
            return Optional.of("global");
        }
        if (text.startsWith("player:")) {
            return name(server, text.substring(7)).map(name -> "player " + name);
        }
        if (text.startsWith("group:")) {
            return group(text.substring(6)).map(group -> "group " + group);
        }
        return Optional.empty();
    }

    private static Optional<String> text(String value) {
        boolean clean = !value.isBlank() && value.length() <= 256 && value.chars().noneMatch(Character::isISOControl);
        return clean ? Optional.of(value.trim()) : Optional.empty();
    }

    private static Optional<String> group(String value) {
        return LockGroup.isValidName(value) ? Optional.of(value) : Optional.empty();
    }

    private static Optional<String> id(String text) {
        return SHORT_ID.matcher(text).matches() ? Optional.of(text) : Optional.empty();
    }

    private static Optional<String> name(MinecraftServer server, String uuidText) {
        UUID uuid = ViewBuilder.parseUuid(uuidText);
        if (uuid == null) {
            return Optional.empty();
        }
        return KnownPlayers.name(server, uuid).filter(name -> NAME.matcher(name).matches());
    }
}
