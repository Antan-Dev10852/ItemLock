package antan.itemlock;

import antan.itemlock.config.ConfigManager;
import antan.itemlock.enforcement.InventoryScanner;
import antan.itemlock.lock.LockService;
import antan.itemlock.network.ServerNetwork;
import antan.itemlock.platform.PlatformService;
import antan.itemlock.recovery.RecoveryService;
import antan.itemlock.storage.AsyncWriter;
import antan.itemlock.storage.ConfiscationStore;
import antan.itemlock.storage.HistoryLog;
import antan.itemlock.storage.LockRepository;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class ItemLock {
    public static final String MOD_ID = "itemlock";
    public static final Logger LOGGER = LoggerFactory.getLogger("Item Lock");

    private static PlatformService platform;
    private static MinecraftServer server;
    private static ConfigManager configManager;
    private static LockService lockService;
    private static ConfiscationStore confiscationStore;
    private static HistoryLog historyLog;
    private static AsyncWriter writer;
    private static long tickCounter;

    private ItemLock() {
    }

    public static void init(PlatformService platformService) {
        if (platform != null) {
            throw new IllegalStateException("Item Lock is already initialized");
        }
        platform = Objects.requireNonNull(platformService, "platformService");
        configManager = new ConfigManager(platform.configDirectory());
        configManager.load();
        LOGGER.info("Initializing Item Lock on {}", platform.loaderName());
    }

    public static PlatformService platform() {
        return Objects.requireNonNull(platform, "Item Lock is not initialized");
    }

    public static Optional<MinecraftServer> server() {
        return Optional.ofNullable(server);
    }

    public static ConfigManager configManager() {
        return Objects.requireNonNull(configManager, "Item Lock is not initialized");
    }

    public static Optional<LockService> locks() {
        return Optional.ofNullable(lockService);
    }

    public static Optional<ConfiscationStore> confiscations() {
        return Optional.ofNullable(confiscationStore);
    }

    public static void onServerTick(MinecraftServer tickingServer) {
        if (lockService == null || confiscationStore == null) {
            return;
        }
        tickCounter++;
        int interval = configManager().config().enforcement.fallbackScanIntervalTicks;
        if (tickCounter % interval == 0) {
            InventoryScanner.scanAll(tickingServer);
        }
        if (tickCounter % 600 == 0 && writer != null) {
            writer.retry();
        }
        if (tickCounter % 6000 == 0) {
            try {
                lockService.purgeExpired();
            } catch (IOException exception) {
                LOGGER.error("Could not remove expired locks", exception);
            }
            purgeConfiscated();
        }
    }

    public static Optional<HistoryLog> history() {
        return Optional.ofNullable(historyLog);
    }

    public static void recordHistory(Collection<HistoryLog.Event> events) {
        if (historyLog == null || events.isEmpty() || !configManager().config().confiscation.logging) {
            return;
        }
        historyLog.append(events);
    }

    private static void purgeConfiscated() {
        int days = configManager().config().confiscation.autoDestroyAfterDays;
        if (days <= 0 || confiscationStore == null) {
            return;
        }
        List<ConfiscationStore.ConfiscatedItem> removed = confiscationStore.purgeOlderThan(Instant.now().minus(days, ChronoUnit.DAYS));
        recordHistory(removed.stream()
                .map(item -> HistoryLog.Event.of(HistoryLog.Type.AUTO_DESTROYED, item.owner(), item.ownerName(),
                        item.item(), item.count(), "Item Lock", item.scope(), days + " days"))
                .toList());
    }

    public static void onPlayerJoin(ServerPlayer player) {
        RecoveryService.notifyClaimable(player);
    }

    public static void onServerStarting(MinecraftServer startingServer) {
        server = startingServer;
        Path directory = startingServer.getWorldPath(LevelResource.ROOT).resolve(MOD_ID);
        LockRepository repository = new LockRepository(directory);
        try {
            lockService = LockService.open(repository, configManager()::config);
            lockService.purgeExpired();
            writer = new AsyncWriter();
            confiscationStore = ConfiscationStore.open(directory, writer);
            historyLog = HistoryLog.open(directory, writer);
        } catch (IOException exception) {
            throw new IllegalStateException("Item Lock could not load its lock data, refusing to start without restrictions", exception);
        }
    }

    public static void onServerStopped(MinecraftServer stoppedServer) {
        if (server == stoppedServer) {
            if (writer != null) {
                writer.close();
                writer = null;
            }
            server = null;
            lockService = null;
            confiscationStore = null;
            historyLog = null;
            ServerNetwork.clear();
        }
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
