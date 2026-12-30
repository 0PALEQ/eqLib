package com.cookiecraftmods.eqlib.light;

import com.cookiecraftmods.eqlib.core.light.LightBindings;
import java.util.Locale;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.World;
import net.minecraft.block.BlockState;
import net.minecraft.state.properties.BlockStateProperties;

public final class LightInteraction implements LightBindings.Access {
    private final ServerWorld level;
    private final PlayerEntity player;

    private LightInteraction(ServerWorld level, PlayerEntity player) {
        this.level = level;
        this.player = player;
    }

    // let these clicks reach the block if your mod handles them first
    public static boolean handles(BlockState state, PlayerEntity player) {
        return player.getMainHandItem().isEmpty() && !player.isSpectator() && player.mayBuild()
                && (LightTags.control(state) || (player.isShiftKeyDown() && LightTags.source(state)));
    }

    public static boolean use(BlockState state, World level, BlockPos pos, PlayerEntity player) {
        if (!handles(state, player)) return false;
        if (level instanceof ServerWorld) {
            ServerWorld server = (ServerWorld) level;
            LightBindings.Result result = LightData.get(server).use(
                    new LightInteraction(server, player), player, server.getGameTime(), pos.asLong(), player.isShiftKeyDown());
            if (result == LightBindings.Result.ON || result == LightBindings.Result.OFF) {
                server.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundCategory.BLOCKS, 0.3F,
                        result == LightBindings.Result.ON ? 0.6F : 0.5F);
            } else {
                LightTags.message(player, "eqlib.light." + result.name().toLowerCase(Locale.ROOT));
            }
        }
        return true;
    }

    public static void replaced(World level, BlockPos pos, BlockState before, BlockState after) {
        if (before != null && before.getBlock() != after.getBlock() && level instanceof ServerWorld
                && (LightTags.control(before) || LightTags.source(before))) {
            LightData.get((ServerWorld) level).forget(pos.asLong());
        }
    }

    @Override public boolean accessible(long packed) {
        BlockPos pos = BlockPos.of(packed);
        // don't load a chunk just to flip a light
        return level.hasChunkAt(pos) && level.mayInteract(player, pos);
    }

    @Override public boolean isSwitch(long pos) {
        return LightTags.control(level.getBlockState(BlockPos.of(pos)));
    }

    @Override public Boolean lit(long pos) {
        BlockState state = level.getBlockState(BlockPos.of(pos));
        return LightTags.source(state) && state.hasProperty(BlockStateProperties.LIT)
                ? state.getValue(BlockStateProperties.LIT) : null;
    }

    @Override public void setLight(long packed, boolean on) {
        BlockPos pos = BlockPos.of(packed);
        level.setBlock(pos, level.getBlockState(pos).setValue(BlockStateProperties.LIT, on), 3);
    }

    @Override public void setSwitch(long packed, boolean on) {
        BlockPos pos = BlockPos.of(packed);
        BlockState state = level.getBlockState(pos);
        if (state.hasProperty(BlockStateProperties.POWERED)) {
            level.setBlock(pos, state.setValue(BlockStateProperties.POWERED, on), 3);
        } else if (state.hasProperty(BlockStateProperties.LIT)) {
            level.setBlock(pos, state.setValue(BlockStateProperties.LIT, on), 3);
        }
    }
}
