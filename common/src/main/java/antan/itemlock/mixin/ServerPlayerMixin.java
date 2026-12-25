package antan.itemlock.mixin;

import antan.itemlock.enforcement.ItemLockEnforcer;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    @Inject(method = "drop(Z)Z", at = @At("HEAD"), cancellable = true)
    private void itemlock$drop(boolean dropStack, CallbackInfoReturnable<Boolean> cir) {
        if (ItemLockEnforcer.blocksSelectedDrop((ServerPlayer) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
