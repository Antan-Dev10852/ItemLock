package antan.itemlock.command;

import antan.itemlock.ItemLock;
import antan.itemlock.enforcement.InventoryScanner;
import antan.itemlock.lock.ItemLockEntry;
import antan.itemlock.lock.LockHolder;
import antan.itemlock.lock.LockScope;
import antan.itemlock.lock.LockService;
import antan.itemlock.lock.LockTargets;
import antan.itemlock.message.Messages;
import antan.itemlock.storage.HistoryLog;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.time.Instant;
import java.util.Collection;
import java.util.List;

final class LockActions {
    private LockActions() {
    }

    static int lockPlayers(CommandSourceStack source, Collection<GameProfile> profiles, ResourceLocation key,
                           LockOptions options) throws CommandSyntaxException {
        int changed = 0;
        for (GameProfile profile : profiles) {
            changed += lock(source, LockHolder.player(profile.getId(), profile.getName()), key, options);
        }
        return changed;
    }

    static int unlockPlayers(CommandSourceStack source, Collection<GameProfile> profiles, ResourceLocation key)
            throws CommandSyntaxException {
        int changed = 0;
        for (GameProfile profile : profiles) {
            changed += unlock(source, LockHolder.player(profile.getId(), profile.getName()), key);
        }
        return changed;
    }

    static int lock(CommandSourceStack source, LockHolder holder, ResourceLocation key, LockOptions options)
            throws CommandSyntaxException {
        LockService service = ItemLockCommand.service();
        boolean exception = LockTargets.isException(key);
        String label = shown(key);
        ItemLockEntry entry = new ItemLockEntry(key, ItemLockCommand.actor(source), Instant.now(), options.expiresAt(),
                options.condition(), options.actions(), options.reason());
        try {
            if (!service.add(holder, entry)) {
                source.sendFailure((exception ? Messages.EXCEPT_ALREADY : already(holder)).get(label, holder.name()));
                return 0;
            }
        } catch (IOException ioException) {
            return ItemLockCommand.saveFailed(source, ioException);
        }
        source.sendSuccess(() -> (exception ? Messages.EXCEPT_ADDED : locked(holder)).get(label, holder.name()), true);
        record(HistoryLog.Type.LOCK_ADDED, source, holder, key, options.detail());
        InventoryScanner.scanAll(source.getServer());
        return 1;
    }

    static int unlock(CommandSourceStack source, LockHolder holder, ResourceLocation key) throws CommandSyntaxException {
        LockService service = ItemLockCommand.service();
        boolean exception = LockTargets.isException(key);
        String label = shown(key);
        try {
            if (!service.remove(holder, key)) {
                source.sendFailure((exception ? Messages.EXCEPT_MISSING : missing(holder)).get(label, holder.name()));
                return 0;
            }
        } catch (IOException ioException) {
            return ItemLockCommand.saveFailed(source, ioException);
        }
        source.sendSuccess(() -> (exception ? Messages.EXCEPT_REMOVED : unlocked(holder)).get(label, holder.name()), true);
        record(HistoryLog.Type.LOCK_REMOVED, source, holder, key, "");
        return 1;
    }

    private static Messages.Msg locked(LockHolder holder) {
        return holder.scope() == LockScope.GLOBAL ? Messages.GLOBAL_LOCKED : Messages.PLAYER_LOCKED;
    }

    private static Messages.Msg unlocked(LockHolder holder) {
        return holder.scope() == LockScope.GLOBAL ? Messages.GLOBAL_UNLOCKED : Messages.PLAYER_UNLOCKED;
    }

    private static Messages.Msg already(LockHolder holder) {
        return holder.scope() == LockScope.GLOBAL ? Messages.GLOBAL_ALREADY : Messages.PLAYER_ALREADY;
    }

    private static Messages.Msg missing(LockHolder holder) {
        return holder.scope() == LockScope.GLOBAL ? Messages.GLOBAL_NOT_LOCKED : Messages.PLAYER_NOT_LOCKED;
    }

    private static String shown(ResourceLocation key) {
        if (LockTargets.isException(key)) {
            return LockTargets.unwrap(key).map(ResourceLocation::toString).orElse(key.toString());
        }
        return LockTargets.display(key);
    }

    private static void record(HistoryLog.Type type, CommandSourceStack source, LockHolder holder, ResourceLocation key,
                               String detail) {
        boolean player = holder.scope() == LockScope.PLAYER;
        String note = holder.scope() == LockScope.GROUP ? "group " + holder.name() + (detail.isEmpty() ? "" : ", " + detail) : detail;
        ItemLock.recordHistory(List.of(HistoryLog.Event.of(type, player ? holder.uuid().toString() : null,
                player ? holder.name() : null, LockTargets.display(key), 0,
                ItemLockCommand.actor(source).name(), holder.scope().name(), note)));
    }
}
