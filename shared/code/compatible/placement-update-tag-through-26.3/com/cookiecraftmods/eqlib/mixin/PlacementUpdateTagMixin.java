package com.cookiecraftmods.eqlib.mixin;

import com.cookiecraftmods.eqlib.placement.PlacementOffsetAccess;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockEntity.class)
public abstract class PlacementUpdateTagMixin {
    @Inject(method = "getUpdateTag", at = @At("HEAD"), cancellable = true)
    private void mdm$syncTag(HolderLookup.Provider lookup, CallbackInfoReturnable<CompoundTag> callback) {
        if (((PlacementOffsetAccess) this).mdm$getPlacementOffset() != null) {
            callback.setReturnValue(((BlockEntity)(Object)this).saveWithoutMetadata(lookup));
        }
    }
}
