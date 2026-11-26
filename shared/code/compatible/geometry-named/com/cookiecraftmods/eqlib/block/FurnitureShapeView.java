package com.cookiecraftmods.eqlib.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;

record FurnitureShapeView(BlockGetter source) implements BlockGetter {
    private BlockGetter reader(BlockPos pos) {
        int x = pos.getX() >> 4;
        int z = pos.getZ() >> 4;
        if (source instanceof Level level) {
            return level.getChunkSource().getChunkForLighting(x, z);
        }
        if (source instanceof WorldGenRegion region) {
            return region.hasChunk(x, z) ? region.getChunk(pos) : null;
        }
        if (source instanceof ChunkAccess chunk) {
            var chunkPos = chunk.getPos();
            return chunkPos.getMinBlockX() >> 4 == x && chunkPos.getMinBlockZ() >> 4 == z ? chunk : null;
        }
        return source;
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        BlockGetter reader = reader(pos);
        return reader == null ? Blocks.AIR.defaultBlockState() : reader.getBlockState(pos);
    }

    @Override
    public BlockEntity getBlockEntity(BlockPos pos) {
        BlockGetter reader = reader(pos);
        if (reader instanceof ImposterProtoChunk proxy) reader = proxy.getWrapped();
        if (reader instanceof LevelChunk chunk) {
            // LevelChunk#getBlockEntity can promote pending NBT and register tickers
            BlockEntity entity = chunk.getBlockEntities().get(pos);
            return entity == null || entity.isRemoved() ? null : entity;
        }
        return reader == null ? null : reader.getBlockEntity(pos);
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        BlockGetter reader = reader(pos);
        return reader == null ? Blocks.AIR.defaultBlockState().getFluidState() : reader.getFluidState(pos);
    }

    @Override
    public int getHeight() {
        return source.getHeight();
    }

    // LevelHeightAccessor renamed getMinBuildHeight to getMinY in newer adapters
    public int getMinBuildHeight() {
        return getMinY();
    }

    public int getMinY() {
        return source.getSectionYFromSectionIndex(0) << 4;
    }
}