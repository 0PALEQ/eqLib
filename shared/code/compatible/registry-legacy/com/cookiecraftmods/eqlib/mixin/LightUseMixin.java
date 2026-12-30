package com.cookiecraftmods.eqlib.mixin;

import com.cookiecraftmods.eqlib.light.LightInteraction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class LightUseMixin {
    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void eqlib$useLight(Level level, Player player, InteractionHand hand, BlockHitResult hit,
                                CallbackInfoReturnable<InteractionResult> callback) {
        if (hand == InteractionHand.MAIN_HAND &&
                LightInteraction.use((BlockState) (Object) this, level, hit.getBlockPos(), player)) {
            callback.setReturnValue(InteractionResult.SUCCESS);
        }
    }
}
