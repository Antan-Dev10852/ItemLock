package antan.itemlock.mixin;

import antan.itemlock.enforcement.ItemLockEnforcer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {
    @Shadow
    @Final
    protected ServerPlayer player;

    @Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
    private void itemlock$useItem(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand,
                                  CallbackInfoReturnable<InteractionResult> cir) {
        if (ItemLockEnforcer.blocksUse(player, stack)) {
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void itemlock$useItemOn(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand,
                                    BlockHitResult hitResult, CallbackInfoReturnable<ItemInteractionResult> cir) {
        if (ItemLockEnforcer.blocksUseOn(player, stack)) {
            cir.setReturnValue(ItemInteractionResult.FAIL);
        }
    }

    @Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true)
    private void itemlock$destroyBlock(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (ItemLockEnforcer.blocksMining(player)) {
            cir.setReturnValue(false);
        }
    }
}
