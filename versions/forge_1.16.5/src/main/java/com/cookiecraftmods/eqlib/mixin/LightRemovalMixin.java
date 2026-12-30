package com.cookiecraftmods.eqlib.mixin;

import com.cookiecraftmods.eqlib.light.LightInteraction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.BlockState;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Chunk.class)
public abstract class LightRemovalMixin {
    @Inject(method = "setBlockState", at = @At("RETURN"))
    private void eqlib$forgetLight(BlockPos pos, BlockState state, boolean moving,
                                   CallbackInfoReturnable<BlockState> callback) {
        LightInteraction.replaced(((Chunk) (Object) this).getLevel(), pos, callback.getReturnValue(), state);
    }
}
