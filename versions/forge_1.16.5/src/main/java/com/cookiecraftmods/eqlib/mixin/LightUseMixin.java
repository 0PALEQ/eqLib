package com.cookiecraftmods.eqlib.mixin;

import com.cookiecraftmods.eqlib.light.LightInteraction;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResultType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockRayTraceResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractBlock.AbstractBlockState.class)
public abstract class LightUseMixin {
    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void eqlib$useLight(World level, PlayerEntity player, Hand hand, BlockRayTraceResult hit,
                                CallbackInfoReturnable<ActionResultType> callback) {
        if (hand == Hand.MAIN_HAND &&
                LightInteraction.use((BlockState) (Object) this, level, hit.getBlockPos(), player)) {
            callback.setReturnValue(ActionResultType.SUCCESS);
        }
    }
}
