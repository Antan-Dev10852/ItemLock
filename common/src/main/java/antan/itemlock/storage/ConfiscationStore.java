package antan.itemlock.storage;

import antan.itemlock.ItemLock;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class ConfiscationStore {
    private static final int FORMAT_VERSION = 1;

    private final Path file;
    private final AsyncWriter writer;
    private List<ConfiscatedItem> items;

    private ConfiscationStore(Path file, AsyncWriter writer, List<ConfiscatedItem> items) {
        this.file = file;
        this.writer = writer;
        this.items = items;
    }

    public static ConfiscationStore open(Path directory, AsyncWriter writer) throws IOException {
        Path file = directory.resolve("confiscated.json");
        Path backup = JsonFiles.sibling(file, ".bak");
        if (Files.notExists(file) && Files.notExists(backup)) {
            return new ConfiscationStore(file, writer, List.of());
        }
        try {
            return new ConfiscationStore(file, writer, validate(JsonFiles.read(file, Document.class)));
        } catch (IOException exception) {
            ItemLock.LOGGER.error("Could not load {}, trying the backup", file, exception);
            List<ConfiscatedItem> recovered = validate(JsonFiles.read(backup, Document.class));
            if (Files.exists(file)) {
                Files.copy(file, JsonFiles.sibling(file, ".broken"), StandardCopyOption.REPLACE_EXISTING);
            }
            Files.copy(backup, file, StandardCopyOption.REPLACE_EXISTING);
            return new ConfiscationStore(file, writer, recovered);
        }
    }

    public List<ConfiscatedItem> items() {
        return items;
    }

    public long countFor(String owner) {
        return items.stream().filter(item -> item.owner().equals(owner)).count();
    }

    public void addAll(Collection<ConfiscatedItem> added) {
        if (added.isEmpty()) {
            return;
        }
        List<ConfiscatedItem> updated = new ArrayList<>(items);
        updated.addAll(added);
        persist(updated);
    }

    public void remove(ConfiscatedItem item) {
        List<ConfiscatedItem> updated = new ArrayList<>(items);
        if (updated.removeIf(existing -> existing.id().equals(item.id()))) {
            persist(updated);
        }
    }

    public List<ConfiscatedItem> purgeOlderThan(Instant cutoff) {
        List<ConfiscatedItem> removed = new ArrayList<>();
        List<ConfiscatedItem> kept = new ArrayList<>();
        for (ConfiscatedItem item : items) {
            if (isOlder(item, cutoff)) {
                removed.add(item);
            } else {
                kept.add(item);
            }
        }
        if (!removed.isEmpty()) {
            persist(kept);
        }
        return removed;
    }

    private static boolean isOlder(ConfiscatedItem item, Instant cutoff) {
        try {
            return item.confiscatedAt() != null && Instant.parse(item.confiscatedAt()).isBefore(cutoff);
        } catch (DateTimeParseException exception) {
            return false;
        }
    }

    public boolean writable() {
        return writer.healthy(file);
    }

    private void persist(List<ConfiscatedItem> updated) {
        items = List.copyOf(updated);
        writer.submit(file, new Document(FORMAT_VERSION, items));
    }

    private static List<ConfiscatedItem> validate(Document document) throws IOException {
        if (document.version() != FORMAT_VERSION || document.items() == null) {
            throw new IOException("Unsupported or incomplete confiscation data");
        }
        for (ConfiscatedItem item : document.items()) {
            if (item == null || item.id() == null || item.owner() == null || item.item() == null || item.stack() == null) {
                throw new IOException("Incomplete confiscation record");
            }
        }
        return List.copyOf(document.items());
    }

    public record ConfiscatedItem(String id, String owner, String ownerName, String item, int count, String stack,
                                  String scope, String location, String mode, String confiscatedAt) {
    }

    private record Document(int version, List<ConfiscatedItem> items) {
    }
}
