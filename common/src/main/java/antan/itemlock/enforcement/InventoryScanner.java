package antan.itemlock.enforcement;

import antan.itemlock.ItemLock;
import antan.itemlock.api.InventoryProvider;
import antan.itemlock.api.ItemLockApi;
import antan.itemlock.config.ConfiscationMode;
import antan.itemlock.config.ItemLockConfig;
import antan.itemlock.config.OverflowAction;
import antan.itemlock.lock.LockAction;
import antan.itemlock.lock.LockMatch;
import antan.itemlock.lock.LockService;
import antan.itemlock.message.Messages;
import antan.itemlock.permission.PermissionService;
import antan.itemlock.storage.ConfiscationStore;
import antan.itemlock.storage.ConfiscationStore.ConfiscatedItem;
import antan.itemlock.storage.HistoryLog;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

public final class InventoryScanner {
    private static final int MAX_NESTING = 4;

    private InventoryScanner() {
    }

    public static void scanAll(MinecraftServer server) {
        for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) {
            scan(player);
        }
    }

    public static void scan(ServerPlayer player) {
        ItemLockConfig config = ItemLock.configManager().config();
        if (!config.general.enabled) {
            return;
        }
        Optional<LockService> service = ItemLock.locks();
        Optional<ConfiscationStore> store = ItemLock.confiscations();
        if (service.isEmpty() || store.isEmpty() || service.get().snapshot().isEmpty()) {
            return;
        }
        if (PermissionService.bypasses(player)) {
            return;
        }
        unequip(player, config);
        List<Pending> pending = collect(player, stack -> ItemLockEnforcer.match(player, stack));
        if (pending.isEmpty()) {
            return;
        }
        if (config.confiscation.mode == ConfiscationMode.DELETE) {
            List<HistoryLog.Event> events = new ArrayList<>();
            for (Pending unit : pending) {
                finish(player, unit, HistoryLog.Type.DELETED, events);
            }
            ItemLock.recordHistory(events);
            return;
        }
        store(player, pending, store.get(), config);
    }

    public static int preview(ServerPlayer player, Function<ItemStack, Optional<LockMatch>> matcher) {
        if (PermissionService.bypasses(player)) {
            return 0;
        }
        return collect(player, matcher).stream()
                .flatMap(unit -> unit.items().stream())
                .mapToInt(found -> found.stack().getCount())
                .sum();
    }

    private static void unequip(ServerPlayer player, ItemLockConfig config) {
        if (!config.enforcement.blockEquip) {
            return;
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (!slot.isArmor()) {
                continue;
            }
            ItemStack worn = player.getItemBySlot(slot);
            if (ItemLockEnforcer.match(player, worn, LockAction.EQUIP).isEmpty()
                    || ItemLockEnforcer.match(player, worn).isPresent()) {
                continue;
            }
            ItemStack moved = worn.copy();
            player.setItemSlot(slot, ItemStack.EMPTY);
            int free = player.getInventory().getFreeSlot();
            if (free >= 0) {
                player.getInventory().setItem(free, moved);
            } else {
                player.drop(moved, false);
            }
        }
    }

    private static List<Pending> collect(ServerPlayer player, Function<ItemStack, Optional<LockMatch>> matcher) {
        ItemLockConfig config = ItemLock.configManager().config();
        boolean nested = config.enforcement.scanNestedContainers;
        List<Pending> pending = new ArrayList<>();
        if (config.enforcement.checkInventory) {
            collectContainer(matcher, player.getInventory(), Messages.LOCATION_INVENTORY, nested, pending);
            collectStack(matcher, player.containerMenu.getCarried(),
                    () -> player.containerMenu.setCarried(ItemStack.EMPTY), Messages.LOCATION_CURSOR, nested, pending);
        }
        if (config.enforcement.checkEnderChest) {
            collectContainer(matcher, player.getEnderChestInventory(), Messages.LOCATION_ENDER, nested, pending);
        }
        if (config.enforcement.moddedInventories) {
            for (InventoryProvider provider : ItemLockApi.inventoryProviders()) {
                try {
                    provider.collect(player, (location, slot) -> collectStack(
                            matcher, slot.get(), slot::clear, new Messages.Msg(location, location), nested, pending));
                } catch (RuntimeException exception) {
                    ItemLock.LOGGER.error("An inventory provider failed", exception);
                }
            }
        }
        return pending;
    }

    private static void collectContainer(Function<ItemStack, Optional<LockMatch>> matcher, Container container, Messages.Msg location,
                                         boolean nested, List<Pending> pending) {
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            int index = slot;
            collectStack(matcher, container.getItem(slot), () -> container.setItem(index, ItemStack.EMPTY),
                    location, nested, pending);
        }
    }

    private static void collectStack(Function<ItemStack, Optional<LockMatch>> matcher, ItemStack stack, Runnable clear, Messages.Msg location,
                                     boolean nested, List<Pending> pending) {
        if (stack.isEmpty()) {
            return;
        }
        Optional<LockMatch> match = matcher.apply(stack);
        if (match.isPresent()) {
            pending.add(new Pending(List.of(new Found(stack, match.get())), clear, location));
            return;
        }
        if (!nested) {
            return;
        }
        ItemStack staged = stack.copy();
        List<Found> found = new ArrayList<>();
        if (extract(matcher, staged, 0, found)) {
            pending.add(new Pending(found, () -> writeBack(stack, staged), location));
        }
    }

    private static boolean extract(Function<ItemStack, Optional<LockMatch>> matcher, ItemStack holder, int depth, List<Found> found) {
        if (depth > MAX_NESTING) {
            return false;
        }
        boolean changed = false;
        ItemContainerContents contents = holder.get(DataComponents.CONTAINER);
        if (contents != null) {
            List<ItemStack> items = new ArrayList<>(contents.stream().toList());
            if (filter(matcher, items, depth, found)) {
                holder.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(items));
                changed = true;
            }
        }
        BundleContents bundle = holder.get(DataComponents.BUNDLE_CONTENTS);
        if (bundle != null) {
            List<ItemStack> items = new ArrayList<>();
            for (ItemStack inner : bundle.items()) {
                items.add(inner.copy());
            }
            if (filter(matcher, items, depth, found)) {
                items.removeIf(ItemStack::isEmpty);
                holder.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(items));
                changed = true;
            }
        }
        return changed;
    }

    private static boolean filter(Function<ItemStack, Optional<LockMatch>> matcher, List<ItemStack> items, int depth, List<Found> found) {
        boolean changed = false;
        for (int index = 0; index < items.size(); index++) {
            ItemStack inner = items.get(index);
            if (inner.isEmpty()) {
                continue;
            }
            Optional<LockMatch> match = matcher.apply(inner);
            if (match.isPresent()) {
                found.add(new Found(inner, match.get()));
                items.set(index, ItemStack.EMPTY);
                changed = true;
            } else if (extract(matcher, inner, depth + 1, found)) {
                changed = true;
            }
        }
        return changed;
    }

    private static void writeBack(ItemStack live, ItemStack staged) {
        ItemContainerContents contents = staged.get(DataComponents.CONTAINER);
        if (contents != null) {
            live.set(DataComponents.CONTAINER, contents);
        }
        BundleContents bundle = staged.get(DataComponents.BUNDLE_CONTENTS);
        if (bundle != null) {
            live.set(DataComponents.BUNDLE_CONTENTS, bundle);
        }
    }

    private static void store(ServerPlayer player, List<Pending> pending, ConfiscationStore store, ItemLockConfig config) {
        if (!store.writable()) {
            ItemLock.LOGGER.warn("Confiscation storage cannot be written, leaving restricted items in place");
            return;
        }
        String owner = player.getUUID().toString();
        long stored = store.countFor(owner);
        List<Pending> accepted = new ArrayList<>();
        List<Pending> overflow = new ArrayList<>();
        List<ConfiscatedItem> records = new ArrayList<>();
        for (Pending unit : pending) {
            if (stored + records.size() + unit.items().size() > config.confiscation.maxStoredStacksPerPlayer) {
                overflow.add(unit);
                continue;
            }
            for (Found found : unit.items()) {
                records.add(new ConfiscatedItem(
                        UUID.randomUUID().toString(),
                        owner,
                        player.getGameProfile().getName(),
                        BuiltInRegistries.ITEM.getKey(found.stack().getItem()).toString(),
                        found.stack().getCount(),
                        found.stack().save(player.registryAccess()).toString(),
                        found.match().scope().name(),
                        unit.location().key(),
                        config.confiscation.mode.name(),
                        Instant.now().toString()));
            }
            accepted.add(unit);
        }
        store.addAll(records);
        List<HistoryLog.Event> events = new ArrayList<>();
        for (Pending unit : accepted) {
            finish(player, unit, HistoryLog.Type.CONFISCATED, events);
        }
        if (!overflow.isEmpty()) {
            Notifier.storageFull(player);
            if (config.confiscation.overflowAction != OverflowAction.KEEP) {
                HistoryLog.Type type = config.confiscation.overflowAction == OverflowAction.DROP
                        ? HistoryLog.Type.DROPPED : HistoryLog.Type.DELETED;
                for (Pending unit : overflow) {
                    finish(player, unit, type, events);
                }
            }
        }
        ItemLock.recordHistory(events);
    }

    private static void finish(ServerPlayer player, Pending unit, HistoryLog.Type type, List<HistoryLog.Event> events) {
        unit.removal().run();
        for (Found found : unit.items()) {
            ResourceLocation item = BuiltInRegistries.ITEM.getKey(found.stack().getItem());
            int count = found.stack().getCount();
            if (type == HistoryLog.Type.DROPPED) {
                player.drop(found.stack().copy(), false);
            }
            Notifier.removed(player, found.match(), item, count, unit.location(), type == HistoryLog.Type.DELETED);
            events.add(HistoryLog.Event.of(type, player.getUUID().toString(), player.getGameProfile().getName(),
                    item.toString(), count, "Item Lock", found.match().scope().name(), unit.location().key()));
        }
    }

    private record Found(ItemStack stack, LockMatch match) {
    }

    private record Pending(List<Found> items, Runnable removal, Messages.Msg location) {
    }
}
