package antan.itemlock.enforcement;

import antan.itemlock.ItemLock;
import antan.itemlock.config.ItemLockConfig;
import antan.itemlock.lock.LockAction;
import antan.itemlock.lock.LockMatch;
import antan.itemlock.lock.LockService;
import antan.itemlock.permission.PermissionService;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.inventory.MerchantResultSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

public final class ItemLockEnforcer {
    private static final int OUTSIDE_SLOT = -999;
    private static final int FIRST_ARMOR_SLOT = 36;

    private ItemLockEnforcer() {
    }

    public static Optional<LockMatch> match(Player player, ItemStack stack) {
        return match(player, stack, LockAction.POSSESS);
    }

    public static Optional<LockMatch> match(Player player, ItemStack stack, LockAction action) {
        if (!(player instanceof ServerPlayer serverPlayer) || stack.isEmpty()) {
            return Optional.empty();
        }
        Optional<LockService> service = ItemLock.locks();
        if (service.isEmpty()) {
            return Optional.empty();
        }
        Optional<LockMatch> match = service.get().findLock(serverPlayer, stack, action);
        if (match.isPresent() && PermissionService.bypasses(serverPlayer)) {
            return Optional.empty();
        }
        return match;
    }

    public static boolean blocksPickup(Player player, ItemStack stack) {
        return enforcement().blockPickup && deny(player, stack, EnforcementAction.PICKUP);
    }

    public static boolean blocksInsertion(Player player, ItemStack stack) {
        return enforcement().blockPickup && deny(player, stack, EnforcementAction.INSERT);
    }

    public static boolean blocksSlotPlacement(Player player, int containerSlot, ItemStack stack) {
        if (containerSlot >= FIRST_ARMOR_SLOT && enforcement().blockEquip && deny(player, stack, EnforcementAction.EQUIP)) {
            return true;
        }
        return enforcement().blockTransfer && deny(player, stack, EnforcementAction.SLOT);
    }

    public static boolean blocksUse(Player player, ItemStack stack) {
        Equipable equipable = Equipable.get(stack);
        if (equipable != null && equipable.getEquipmentSlot().isArmor()) {
            return enforcement().blockEquip && deny(player, stack, EnforcementAction.EQUIP);
        }
        return enforcement().blockUse && deny(player, stack, EnforcementAction.USE);
    }

    public static boolean blocksUseOn(Player player, ItemStack stack) {
        return enforcement().blockUse && deny(player, stack, EnforcementAction.USE);
    }

    public static boolean blocksEntityInteraction(Player player, InteractionHand hand) {
        return enforcement().blockUse && deny(player, player.getItemInHand(hand), EnforcementAction.USE);
    }

    public static boolean blocksAttack(Player player) {
        return enforcement().blockAttack && deny(player, player.getMainHandItem(), EnforcementAction.ATTACK);
    }

    public static boolean blocksMining(Player player) {
        return enforcement().blockMine && deny(player, player.getMainHandItem(), EnforcementAction.MINE);
    }

    public static boolean blocksSelectedDrop(ServerPlayer player) {
        ItemStack stack = player.getInventory().getItem(player.getInventory().selected);
        if (!enforcement().blockDrop || !deny(player, stack, EnforcementAction.DROP)) {
            return false;
        }
        player.containerMenu.sendAllDataToRemote();
        return true;
    }

    public static boolean blocksClick(AbstractContainerMenu menu, int slotId, ClickType type, Player player) {
        if (!(player instanceof ServerPlayer) || type == ClickType.QUICK_CRAFT) {
            return false;
        }
        if (slotId == OUTSIDE_SLOT) {
            return refuse(menu, player, menu.getCarried(), enforcement().blockDrop, EnforcementAction.DROP);
        }
        if (slotId < 0 || slotId >= menu.slots.size()) {
            return false;
        }
        Slot slot = menu.slots.get(slotId);
        ItemStack stack = slot.getItem();
        if (stack.isEmpty()) {
            return false;
        }
        if (type == ClickType.THROW) {
            return refuse(menu, player, stack, enforcement().blockDrop, EnforcementAction.DROP);
        }
        if (slot.container == player.getInventory()) {
            return false;
        }
        boolean result = isResultSlot(slot);
        ItemLockConfig.Enforcement settings = enforcement();
        boolean enabled = result ? settings.blockCrafting : settings.blockTransfer && settings.checkContainers;
        return refuse(menu, player, stack, enabled, result ? EnforcementAction.CRAFT : EnforcementAction.TRANSFER);
    }

    private static boolean refuse(AbstractContainerMenu menu, Player player, ItemStack stack, boolean enabled,
                                  EnforcementAction action) {
        if (!enabled || !deny(player, stack, action)) {
            return false;
        }
        menu.sendAllDataToRemote();
        return true;
    }

    private static boolean isResultSlot(Slot slot) {
        return slot instanceof ResultSlot
                || slot instanceof FurnaceResultSlot
                || slot instanceof MerchantResultSlot
                || slot.container instanceof ResultContainer;
    }

    private static boolean deny(Player player, ItemStack stack, EnforcementAction action) {
        Optional<LockMatch> match = match(player, stack, action.lockAction());
        if (match.isEmpty()) {
            return false;
        }
        Notifier.denied((ServerPlayer) player, match.get(), action, BuiltInRegistries.ITEM.getKey(stack.getItem()));
        return true;
    }

    private static ItemLockConfig.Enforcement enforcement() {
        return ItemLock.configManager().config().enforcement;
    }
}
