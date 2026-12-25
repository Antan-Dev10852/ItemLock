package antan.itemlock.storage;

import antan.itemlock.ItemLock;
import antan.itemlock.lock.ItemLockEntry;
import antan.itemlock.lock.LockAction;
import antan.itemlock.lock.LockGroup;
import antan.itemlock.lock.LockActor;
import antan.itemlock.lock.LockCondition;
import antan.itemlock.lock.LockSnapshot;
import antan.itemlock.lock.PlayerLocks;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class LockRepository {
    private static final int FORMAT_VERSION = 1;

    private final Path file;
    private final Path backup;

    public LockRepository(Path directory) {
        this.file = directory.resolve("locks.json");
        this.backup = JsonFiles.sibling(file, ".bak");
    }

    public LockSnapshot load() throws IOException {
        if (Files.notExists(file) && Files.notExists(backup)) {
            return LockSnapshot.EMPTY;
        }
        try {
            return decode(JsonFiles.read(file, Document.class));
        } catch (IOException exception) {
            ItemLock.LOGGER.error("Could not load {}, trying the backup", file, exception);
            LockSnapshot recovered = decode(JsonFiles.read(backup, Document.class));
            if (Files.exists(file)) {
                Files.copy(file, JsonFiles.sibling(file, ".broken"), StandardCopyOption.REPLACE_EXISTING);
            }
            Files.copy(backup, file, StandardCopyOption.REPLACE_EXISTING);
            return recovered;
        }
    }

    public void save(LockSnapshot snapshot) throws IOException {
        if (Files.exists(file)) {
            Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
        }
        JsonFiles.write(file, encode(snapshot));
    }

    private static Document encode(LockSnapshot snapshot) {
        Map<String, PlayerData> players = new LinkedHashMap<>();
        snapshot.players().forEach((uuid, locks) ->
                players.put(uuid.toString(), new PlayerData(locks.lastKnownName(), encodeEntries(locks.locks()))));
        Map<String, GroupData> groups = new LinkedHashMap<>();
        snapshot.groups().values().forEach(group -> {
            Map<String, String> members = new LinkedHashMap<>();
            group.members().forEach((uuid, name) -> members.put(uuid.toString(), name));
            groups.put(group.name(), new GroupData(encodeEntries(group.locks()), members));
        });
        return new Document(FORMAT_VERSION, encodeEntries(snapshot.global()), players, groups);
    }

    private static List<EntryData> encodeEntries(Map<ResourceLocation, ItemLockEntry> entries) {
        List<EntryData> encoded = new ArrayList<>();
        entries.values().stream()
                .sorted((first, second) -> first.item().compareTo(second.item()))
                .forEach(entry -> encoded.add(new EntryData(
                        entry.item().toString(),
                        entry.creator().uuid() == null ? null : entry.creator().uuid().toString(),
                        entry.creator().name(),
                        entry.createdAt().toString(),
                        entry.expiresAt() == null ? null : entry.expiresAt().toString(),
                        entry.condition() == null ? null : entry.condition().serialize(),
                        entry.actions().isEmpty() ? null : entry.actions().stream().sorted().map(LockAction::key).toList(),
                        entry.reason())));
        return encoded;
    }

    private static LockSnapshot decode(Document document) throws IOException {
        if (document.version() != FORMAT_VERSION || document.global() == null || document.players() == null) {
            throw new IOException("Unsupported or incomplete lock data");
        }
        try {
            Map<UUID, PlayerLocks> players = new HashMap<>();
            for (Map.Entry<String, PlayerData> player : document.players().entrySet()) {
                PlayerData data = player.getValue();
                if (data == null || data.locks() == null) {
                    throw new IOException("Incomplete player lock data for " + player.getKey());
                }
                players.put(UUID.fromString(player.getKey()), new PlayerLocks(data.name(), decodeEntries(data.locks())));
            }
            Map<String, LockGroup> groups = new HashMap<>();
            if (document.groups() != null) {
                for (Map.Entry<String, GroupData> group : document.groups().entrySet()) {
                    GroupData data = group.getValue();
                    if (data == null || data.locks() == null || data.members() == null) {
                        throw new IOException("Incomplete group data for " + group.getKey());
                    }
                    Map<UUID, String> members = new HashMap<>();
                    data.members().forEach((uuid, name) -> members.put(UUID.fromString(uuid), name));
                    groups.put(group.getKey(), new LockGroup(group.getKey(), decodeEntries(data.locks()), members));
                }
            }
            return new LockSnapshot(decodeEntries(document.global()), players, groups);
        } catch (IllegalArgumentException | DateTimeParseException | net.minecraft.ResourceLocationException exception) {
            throw new IOException("Invalid value in lock data", exception);
        }
    }

    private static Map<ResourceLocation, ItemLockEntry> decodeEntries(List<EntryData> entries) throws IOException {
        Map<ResourceLocation, ItemLockEntry> decoded = new HashMap<>();
        for (EntryData data : entries) {
            if (data == null || data.item() == null || data.creatorName() == null || data.createdAt() == null) {
                throw new IOException("Incomplete lock entry");
            }
            ResourceLocation item = ResourceLocation.parse(data.item());
            LockActor creator = new LockActor(
                    data.creator() == null ? null : UUID.fromString(data.creator()),
                    data.creatorName());
            decoded.put(item, new ItemLockEntry(
                    item,
                    creator,
                    Instant.parse(data.createdAt()),
                    data.expiresAt() == null ? null : Instant.parse(data.expiresAt()),
                    data.condition() == null ? null : LockCondition.parse(data.condition())
                            .orElseThrow(() -> new IOException("Invalid lock condition: " + data.condition())),
                    decodeActions(data.actions()),
                    data.reason()));
        }
        return decoded;
    }

    private static Set<LockAction> decodeActions(List<String> actions) throws IOException {
        if (actions == null) {
            return Set.of();
        }
        Set<LockAction> decoded = new java.util.HashSet<>();
        for (String action : actions) {
            decoded.add(LockAction.parse(action).orElseThrow(() -> new IOException("Invalid lock action: " + action)));
        }
        return decoded;
    }

    private record Document(int version, List<EntryData> global, Map<String, PlayerData> players,
                            Map<String, GroupData> groups) {
    }

    private record GroupData(List<EntryData> locks, Map<String, String> members) {
    }

    private record PlayerData(String name, List<EntryData> locks) {
    }

    private record EntryData(String item, String creator, String creatorName, String createdAt, String expiresAt,
                             String condition, List<String> actions, String reason) {
    }
}
