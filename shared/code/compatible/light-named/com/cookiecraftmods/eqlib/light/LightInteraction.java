package com.cookiecraftmods.eqlib.light;

import com.cookiecraftmods.eqlib.core.light.LightBindings;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class LightInteraction implements LightBindings.Access {
    private final ServerLevel level;
    private final Player player;

    private LightInteraction(ServerLevel level, Player player) {
        this.level = level;
        this.player = player;
    }

    // let these clicks reach the block if your mod handles them first
    public static boolean handles(BlockState state, Player player) {
        return player.getMainHandItem().isEmpty() && !player.isSpectator() && player.mayBuild()
                && (LightTags.control(state) || (player.isShiftKeyDown() && LightTags.source(state)));
    }

    public static boolean use(BlockState state, Level level, BlockPos pos, Player player) {
        if (!handles(state, player)) return false;
        if (level instanceof ServerLevel) {
            ServerLevel server = (ServerLevel) level;
            LightBindings.Result result = LightData.get(server).use(
                    new LightInteraction(server, player), player, server.getGameTime(), pos.asLong(), player.isShiftKeyDown());
            if (result == LightBindings.Result.ON || result == LightBindings.Result.OFF) {
                server.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.3F,
                        result == LightBindings.Result.ON ? 0.6F : 0.5F);
            } else {
                LightTags.message(player, "eqlib.light." + result.name().toLowerCase(Locale.ROOT));
            }
        }
        return true;
    }

    public static void replaced(Level level, BlockPos pos, BlockState before, BlockState after) {
        if (before != null && before.getBlock() != after.getBlock() && level instanceof ServerLevel
                && (LightTags.control(before) || LightTags.source(before))) {
            LightData.get((ServerLevel) level).forget(pos.asLong());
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
