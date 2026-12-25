package antan.itemlock.lock;

import antan.itemlock.ItemLock;
import antan.itemlock.config.ItemLockConfig;
import antan.itemlock.storage.LockRepository;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;

public final class LockService {
    private final LockRepository repository;
    private final Supplier<ItemLockConfig> config;
    private LockSnapshot snapshot;

    private LockService(LockRepository repository, Supplier<ItemLockConfig> config, LockSnapshot snapshot) {
        this.repository = repository;
        this.config = config;
        this.snapshot = snapshot;
    }

    public static LockService open(LockRepository repository, Supplier<ItemLockConfig> config) throws IOException {
        return new LockService(repository, config, repository.load());
    }

    public LockSnapshot snapshot() {
        return snapshot;
    }

    public Optional<LockMatch> findLock(ServerPlayer player, ItemStack stack, LockAction action) {
        ItemLockConfig settings = config.get();
        if (!settings.general.enabled) {
            return Optional.empty();
        }
        Instant now = Instant.now();
        Item item = stack.getItem();
        Predicate<ItemLockEntry> usable = entry -> applies(entry, now, player, settings) && entry.restricts(action);
        PlayerLocks own = settings.general.playerLocks ? snapshot.players().get(player.getUUID()) : null;
        boolean exempt = false;
        if (own != null) {
            ItemLockEntry exception = own.locks().get(LockTargets.except(BuiltInRegistries.ITEM.getKey(item)));
            exempt = exception != null && !exception.isExpired(now);
        }
        if (settings.general.globalLocks && !exempt) {
            Optional<ItemLockEntry> entry = resolve(snapshot.global(), item, stack, now, usable, settings);
            if (entry.isPresent()) {
                return Optional.of(new LockMatch(LockScope.GLOBAL, entry.get(), "global"));
            }
        }
        if (own != null) {
            Optional<ItemLockEntry> entry = resolve(own.locks(), item, stack, now, usable, settings);
            if (entry.isPresent()) {
                return Optional.of(new LockMatch(LockScope.PLAYER, entry.get(), "player"));
            }
        }
        if (settings.advanced.groups && !exempt) {
            for (LockGroup group : groupsOf(player.getUUID())) {
                Optional<ItemLockEntry> entry = resolve(group.locks(), item, stack, now, usable, settings);
                if (entry.isPresent()) {
                    return Optional.of(new LockMatch(LockScope.GROUP, entry.get(), group.name()));
                }
            }
        }
        return Optional.empty();
    }

    public List<LockGroup> groupsOf(UUID player) {
        if (snapshot.groups().isEmpty()) {
            return List.of();
        }
        return snapshot.groups().values().stream()
                .filter(group -> group.members().containsKey(player))
                .sorted(Comparator.comparing(LockGroup::name))
                .toList();
    }

    public Optional<ItemLockEntry> lookup(Map<ResourceLocation, ItemLockEntry> locks, Item item) {
        Instant now = Instant.now();
        return resolve(locks, item, null, now, entry -> !entry.isExpired(now), config.get());
    }

    private Optional<ItemLockEntry> resolve(Map<ResourceLocation, ItemLockEntry> locks, Item item, ItemStack stack,
                                            Instant now, Predicate<ItemLockEntry> usable, ItemLockConfig settings) {
        if (locks.isEmpty()) {
            return Optional.empty();
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        if (stack != null && settings.advanced.variants) {
            for (ItemLockEntry entry : locks.values()) {
                if (LockTargets.isVariant(entry.item()) && usable.test(entry)
                        && LockTargets.variantOf(entry.item()).map(variant -> variant.matches(stack)).orElse(false)) {
                    return Optional.of(entry);
                }
            }
        }
        ItemLockEntry exact = locks.get(id);
        if (exact != null && usable.test(exact)) {
            return Optional.of(exact);
        }
        ItemLockEntry exception = locks.get(LockTargets.except(id));
        if (exception != null && !exception.isExpired(now)) {
            return Optional.empty();
        }
        if (settings.advanced.tags) {
            Holder<Item> holder = BuiltInRegistries.ITEM.wrapAsHolder(item);
            for (ItemLockEntry entry : locks.values()) {
                if (!LockTargets.isTag(entry.item()) || !usable.test(entry)) {
                    continue;
                }
                Optional<TagKey<Item>> tag = LockTargets.tagKey(entry.item());
                if (tag.isPresent() && holder.is(tag.get())) {
                    return Optional.of(entry);
                }
            }
        }
        if (settings.advanced.modWide) {
            ItemLockEntry mod = locks.get(LockTargets.mod(id.getNamespace()));
            if (mod != null && usable.test(mod)) {
                return Optional.of(mod);
            }
        }
        return Optional.empty();
    }

    private static boolean applies(ItemLockEntry entry, Instant now, ServerPlayer player, ItemLockConfig settings) {
        if (entry.isExpired(now)) {
            return false;
        }
        LockCondition condition = entry.condition();
        if (condition == null || !settings.advanced.conditional) {
            return true;
        }
        if (condition.type() == LockCondition.Type.IN_DIMENSION && !settings.advanced.dimensionSpecific) {
            return true;
        }
        return condition.lockApplies(player);
    }

    public Map<ResourceLocation, ItemLockEntry> entries(LockHolder holder) {
        return switch (holder.scope()) {
            case GLOBAL -> snapshot.global();
            case PLAYER -> {
                PlayerLocks locks = snapshot.players().get(holder.uuid());
                yield locks == null ? Map.of() : locks.locks();
            }
            case GROUP -> {
                LockGroup group = snapshot.groups().get(holder.name());
                yield group == null ? Map.of() : group.locks();
            }
        };
    }

    public boolean add(LockHolder holder, ItemLockEntry entry) throws IOException {
        if (holder.scope() == LockScope.GROUP && !snapshot.groups().containsKey(holder.name())) {
            return false;
        }
        ItemLockEntry existing = entries(holder).get(entry.item());
        if (existing != null && !existing.isExpired(Instant.now())) {
            return false;
        }
        Map<ResourceLocation, ItemLockEntry> updated = new HashMap<>(entries(holder));
        updated.put(entry.item(), entry);
        replace(holder, updated);
        return true;
    }

    public boolean remove(LockHolder holder, ResourceLocation key) throws IOException {
        if (!entries(holder).containsKey(key)) {
            return false;
        }
        Map<ResourceLocation, ItemLockEntry> updated = new HashMap<>(entries(holder));
        updated.remove(key);
        replace(holder, updated);
        return true;
    }

    private void replace(LockHolder holder, Map<ResourceLocation, ItemLockEntry> locks) throws IOException {
        switch (holder.scope()) {
            case GLOBAL -> commit(new LockSnapshot(locks, snapshot.players(), snapshot.groups()));
            case PLAYER -> {
                Map<UUID, PlayerLocks> players = new HashMap<>(snapshot.players());
                if (locks.isEmpty()) {
                    players.remove(holder.uuid());
                } else {
                    players.put(holder.uuid(), new PlayerLocks(holder.name(), locks));
                }
                commit(new LockSnapshot(snapshot.global(), players, snapshot.groups()));
            }
            case GROUP -> commitGroup(snapshot.groups().get(holder.name()).withLocks(locks));
        }
    }

    public boolean createGroup(String name) throws IOException {
        if (!LockGroup.isValidName(name) || snapshot.groups().containsKey(name)) {
            return false;
        }
        commitGroup(new LockGroup(name, Map.of(), Map.of()));
        return true;
    }

    public boolean deleteGroup(String name) throws IOException {
        if (!snapshot.groups().containsKey(name)) {
            return false;
        }
        Map<String, LockGroup> groups = new HashMap<>(snapshot.groups());
        groups.remove(name);
        commit(new LockSnapshot(snapshot.global(), snapshot.players(), groups));
        return true;
    }

    public boolean assign(String name, UUID player, String playerName) throws IOException {
        LockGroup group = snapshot.groups().get(name);
        if (group == null || group.members().containsKey(player)) {
            return false;
        }
        commitGroup(group.withMember(player, playerName));
        return true;
    }

    public boolean unassign(String name, UUID player) throws IOException {
        LockGroup group = snapshot.groups().get(name);
        if (group == null || !group.members().containsKey(player)) {
            return false;
        }
        commitGroup(group.withoutMember(player));
        return true;
    }

    private void commitGroup(LockGroup group) throws IOException {
        Map<String, LockGroup> groups = new HashMap<>(snapshot.groups());
        groups.put(group.name(), group);
        commit(new LockSnapshot(snapshot.global(), snapshot.players(), groups));
    }

    public void purgeExpired() throws IOException {
        Instant now = Instant.now();
        Map<ResourceLocation, ItemLockEntry> global = new HashMap<>(snapshot.global());
        boolean changed = global.values().removeIf(entry -> entry.isExpired(now));
        Map<UUID, PlayerLocks> players = new HashMap<>();
        for (Map.Entry<UUID, PlayerLocks> player : snapshot.players().entrySet()) {
            Map<ResourceLocation, ItemLockEntry> locks = new HashMap<>(player.getValue().locks());
            changed |= locks.values().removeIf(entry -> entry.isExpired(now));
            if (!locks.isEmpty()) {
                players.put(player.getKey(), new PlayerLocks(player.getValue().lastKnownName(), locks));
            }
        }
        Map<String, LockGroup> groups = new HashMap<>();
        for (LockGroup group : snapshot.groups().values()) {
            Map<ResourceLocation, ItemLockEntry> locks = new HashMap<>(group.locks());
            changed |= locks.values().removeIf(entry -> entry.isExpired(now));
            groups.put(group.name(), group.withLocks(locks));
        }
        if (changed) {
            commit(new LockSnapshot(global, players, groups));
            ItemLock.LOGGER.info("Removed expired item locks");
        }
    }

    private void commit(LockSnapshot updated) throws IOException {
        repository.save(updated);
        snapshot = updated;
    }
}
