package antan.itemlock.recovery;

import antan.itemlock.ItemLock;
import antan.itemlock.config.ItemLockConfig;
import antan.itemlock.enforcement.ItemLockEnforcer;
import antan.itemlock.message.Messages;
import antan.itemlock.storage.ConfiscationStore;
import antan.itemlock.storage.ConfiscationStore.ConfiscatedItem;
import antan.itemlock.storage.HistoryLog;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.TagParser;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class RecoveryService {
    private RecoveryService() {
    }

    public static Optional<ItemStack> parse(HolderLookup.Provider registries, ConfiscatedItem item) {
        try {
            return ItemStack.parse(registries, TagParser.parseTag(item.stack())).filter(stack -> !stack.isEmpty());
        } catch (CommandSyntaxException exception) {
            ItemLock.LOGGER.error("Could not parse confiscated item {}", item.id(), exception);
            return Optional.empty();
        }
    }

    public static List<ConfiscatedItem> claimable(ServerPlayer player) {
        Optional<ConfiscationStore> store = ItemLock.confiscations();
        if (store.isEmpty()) {
            return List.of();
        }
        String owner = player.getUUID().toString();
        List<ConfiscatedItem> result = new ArrayList<>();
        for (ConfiscatedItem item : store.get().items()) {
            if (item.owner().equals(owner) && parse(player.registryAccess(), item)
                    .map(stack -> ItemLockEnforcer.match(player, stack).isEmpty()).orElse(false)) {
                result.add(item);
            }
        }
        return result;
    }

    public static int claim(ServerPlayer player) {
        ConfiscationStore store = ItemLock.confiscations().orElse(null);
        if (store == null || !store.writable()) {
            return 0;
        }
        List<HistoryLog.Event> events = new ArrayList<>();
        for (ConfiscatedItem item : claimable(player)) {
            if (player.getInventory().getFreeSlot() < 0) {
                break;
            }
            Optional<ItemStack> stack = parse(player.registryAccess(), item);
            if (stack.isEmpty()) {
                continue;
            }
            store.remove(item);
            ItemStack given = stack.get();
            player.getInventory().setItem(player.getInventory().getFreeSlot(), given);
            events.add(HistoryLog.Event.of(HistoryLog.Type.CLAIMED, item.owner(), item.ownerName(), item.item(),
                    item.count(), item.ownerName(), item.scope(), ""));
        }
        ItemLock.recordHistory(events);
        return events.size();
    }

    public static void notifyClaimable(ServerPlayer player) {
        ItemLockConfig.Confiscation settings = ItemLock.configManager().config().confiscation;
        if (!settings.allowClaim || !settings.claimNotice) {
            return;
        }
        int count = claimable(player).size();
        if (count > 0) {
            player.sendSystemMessage(Messages.CLAIM_NOTICE.get(count));
        }
    }
}
