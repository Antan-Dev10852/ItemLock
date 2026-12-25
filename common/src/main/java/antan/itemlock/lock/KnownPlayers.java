package antan.itemlock.lock;

import antan.itemlock.ItemLock;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;

public final class KnownPlayers {
    private KnownPlayers() {
    }

    public static Map<String, UUID> byName(MinecraftServer server) {
        Map<String, UUID> players = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            players.put(player.getGameProfile().getName(), player.getUUID());
        }
        ItemLock.locks().ifPresent(service -> {
            service.snapshot().players().forEach((uuid, locks) ->
                    players.putIfAbsent(locks.lastKnownName() == null ? uuid.toString() : locks.lastKnownName(), uuid));
            service.snapshot().groups().values().forEach(group ->
                    group.members().forEach((uuid, name) -> players.putIfAbsent(name, uuid)));
        });
        return players;
    }

    public static Optional<String> name(MinecraftServer server, UUID uuid) {
        Optional<String> known = byName(server).entrySet().stream()
                .filter(entry -> entry.getValue().equals(uuid))
                .map(Map.Entry::getKey)
                .findFirst();
        if (known.isPresent() || server.getProfileCache() == null) {
            return known;
        }
        return server.getProfileCache().get(uuid).map(profile -> profile.getName());
    }
}
