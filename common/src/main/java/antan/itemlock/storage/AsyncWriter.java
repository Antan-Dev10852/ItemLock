package antan.itemlock.storage;

import antan.itemlock.ItemLock;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public final class AsyncWriter {
    private final Map<Path, Object> pending = new HashMap<>();
    private final Set<Path> failed = ConcurrentHashMap.newKeySet();
    private final ExecutorService executor = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "Item Lock storage");
        thread.setDaemon(true);
        return thread;
    });

    public void submit(Path file, Object document) {
        synchronized (pending) {
            pending.put(file, document);
        }
        executor.execute(() -> write(file));
    }

    public boolean healthy(Path file) {
        return !failed.contains(file);
    }

    public void retry() {
        List.copyOf(failed).forEach(file -> executor.execute(() -> write(file)));
    }

    public void close() {
        retry();
        executor.shutdown();
        try {
            if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                ItemLock.LOGGER.error("Timed out while saving Item Lock data");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    private void write(Path file) {
        Object document;
        synchronized (pending) {
            document = pending.remove(file);
        }
        if (document == null) {
            return;
        }
        try {
            if (Files.exists(file)) {
                Files.copy(file, JsonFiles.sibling(file, ".bak"), StandardCopyOption.REPLACE_EXISTING);
            }
            JsonFiles.write(file, document);
            failed.remove(file);
        } catch (IOException exception) {
            ItemLock.LOGGER.error("Could not save {}", file, exception);
            synchronized (pending) {
                pending.putIfAbsent(file, document);
            }
            failed.add(file);
        }
    }
}
