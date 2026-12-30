package com.cookiecraftmods.eqlib.mixin;

import com.cookiecraftmods.eqlib.light.LightInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunk.class)
public abstract class LightRemovalMixin {
    @Inject(method = "setBlockState", at = @At("RETURN"))
    private void eqlib$forgetLight(BlockPos pos, BlockState state, boolean moving,
                                   CallbackInfoReturnable<BlockState> callback) {
        LightInteraction.replaced(((LevelChunk) (Object) this).getLevel(), pos, callback.getReturnValue(), state);
    }
}
