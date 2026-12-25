package antan.itemlock.storage;

import antan.itemlock.ItemLock;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class HistoryLog {
    private static final int FORMAT_VERSION = 1;
    private static final int MAX_EVENTS = 5000;

    private final Path file;
    private final AsyncWriter writer;
    private List<Event> events;

    private HistoryLog(Path file, AsyncWriter writer, List<Event> events) {
        this.file = file;
        this.writer = writer;
        this.events = events;
    }

    public static HistoryLog open(Path directory, AsyncWriter writer) throws IOException {
        Path file = directory.resolve("history.json");
        Path backup = JsonFiles.sibling(file, ".bak");
        if (Files.notExists(file) && Files.notExists(backup)) {
            return new HistoryLog(file, writer, List.of());
        }
        try {
            return new HistoryLog(file, writer, validate(JsonFiles.read(file, Document.class)));
        } catch (IOException exception) {
            ItemLock.LOGGER.error("Could not load {}, trying the backup", file, exception);
            List<Event> recovered = validate(JsonFiles.read(backup, Document.class));
            if (Files.exists(file)) {
                Files.copy(file, JsonFiles.sibling(file, ".broken"), StandardCopyOption.REPLACE_EXISTING);
            }
            Files.copy(backup, file, StandardCopyOption.REPLACE_EXISTING);
            return new HistoryLog(file, writer, recovered);
        }
    }

    public void append(Collection<Event> added) {
        if (added.isEmpty()) {
            return;
        }
        List<Event> updated = new ArrayList<>(events);
        updated.addAll(added);
        if (updated.size() > MAX_EVENTS) {
            updated = new ArrayList<>(updated.subList(updated.size() - MAX_EVENTS, updated.size()));
        }
        events = List.copyOf(updated);
        writer.submit(file, new Document(FORMAT_VERSION, events));
    }

    public List<Event> newestFirst() {
        List<Event> reversed = new ArrayList<>(events);
        java.util.Collections.reverse(reversed);
        return reversed;
    }

    public List<Event> recent(String player, int limit) {
        List<Event> matches = new ArrayList<>();
        for (int index = events.size() - 1; index >= 0 && matches.size() < limit; index--) {
            Event event = events.get(index);
            if (player.equals(event.player())) {
                matches.add(event);
            }
        }
        return matches;
    }

    private static List<Event> validate(Document document) throws IOException {
        if (document.version() != FORMAT_VERSION || document.events() == null) {
            throw new IOException("Unsupported or incomplete history data");
        }
        for (Event event : document.events()) {
            if (event == null || event.time() == null || event.type() == null) {
                throw new IOException("Incomplete history record");
            }
        }
        return List.copyOf(document.events());
    }

    public enum Type {
        LOCK_ADDED,
        LOCK_REMOVED,
        GROUP_CHANGED,
        DROPPED,
        CLAIMED,
        CONFISCATED,
        DELETED,
        RESTORED,
        TAKEN,
        DESTROYED,
        AUTO_DESTROYED
    }

    public record Event(String time, String type, String player, String playerName, String item, int count,
                        String actor, String scope, String detail) {
        public static Event of(Type type, String player, String playerName, String item, int count,
                               String actor, String scope, String detail) {
            return new Event(Instant.now().toString(), type.name(), player, playerName, item, count, actor, scope, detail);
        }
    }

    private record Document(int version, List<Event> events) {
    }
}
