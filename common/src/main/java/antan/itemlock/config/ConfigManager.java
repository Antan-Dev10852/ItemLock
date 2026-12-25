package antan.itemlock.config;

import antan.itemlock.ItemLock;
import antan.itemlock.storage.JsonFiles;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class ConfigManager {
    private final Path file;
    private ItemLockConfig config = new ItemLockConfig();

    public ConfigManager(Path configDirectory) {
        this.file = configDirectory.resolve(ItemLock.MOD_ID).resolve("config.json");
    }

    public ItemLockConfig config() {
        return config;
    }

    public boolean load() {
        if (Files.notExists(file)) {
            config = new ItemLockConfig();
            return save();
        }
        try {
            config = JsonFiles.read(file, ItemLockConfig.class).validate();
            return save();
        } catch (IOException exception) {
            ItemLock.LOGGER.error("Could not load {}, keeping the previous configuration", file, exception);
            preserveBrokenFile();
            return false;
        }
    }

    private boolean save() {
        try {
            JsonFiles.write(file, config);
            return true;
        } catch (IOException exception) {
            ItemLock.LOGGER.error("Could not save {}", file, exception);
            return false;
        }
    }

    private void preserveBrokenFile() {
        try {
            Files.copy(file, JsonFiles.sibling(file, ".broken"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            ItemLock.LOGGER.error("Could not preserve a copy of {}", file, exception);
        }
    }
}
