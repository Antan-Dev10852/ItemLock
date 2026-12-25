package antan.itemlock.mixin;

import antan.itemlock.enforcement.ItemLockEnforcer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
    @Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
    private void itemlock$playerTouch(Player player, CallbackInfo ci) {
        if (ItemLockEnforcer.blocksPickup(player, ((ItemEntity) (Object) this).getItem())) {
            ci.cancel();
        }
    }
}
