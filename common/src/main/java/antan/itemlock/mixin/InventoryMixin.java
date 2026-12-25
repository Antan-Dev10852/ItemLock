package antan.itemlock.mixin;

import antan.itemlock.enforcement.ItemLockEnforcer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Inventory.class)
public abstract class InventoryMixin {
    @Inject(method = "add(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void itemlock$add(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (ItemLockEnforcer.blocksInsertion(((Inventory) (Object) this).player, stack)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "add(ILnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void itemlock$addToSlot(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (ItemLockEnforcer.blocksInsertion(((Inventory) (Object) this).player, stack)) {
            cir.setReturnValue(false);
        }
    }
}
