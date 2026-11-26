package com.cookiecraftmods.eqlib.block;

import com.cookiecraftmods.eqlib.placement.PlacementOffsetAccess;
import com.mojang.serialization.Lifecycle;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.IdentityHashMap;

public final class FurnitureShapeRegression {
    public static void main(String[] args) throws ReflectiveOperationException {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        // standalone tests have no mod registration phase. Allow construction of fixture blocks without registering their states in the already frozen global registry.
        var holders = MappedRegistry.class.getDeclaredField("unregisteredIntrusiveHolders");
        holders.setAccessible(true);
        var frozen = MappedRegistry.class.getDeclaredField("frozen");
        frozen.setAccessible(true);
        holders.set(BuiltInRegistries.BLOCK, new IdentityHashMap<>());
        frozen.setBoolean(BuiltInRegistries.BLOCK, false);
        BlockState owner;
        FurniturePartBlock helper;
        try {
            owner = new TestFurniture().defaultBlockState();
            helper = new FurniturePartBlock(Block.Properties.of());
        } finally {
            holders.set(BuiltInRegistries.BLOCK, null);
            frozen.setBoolean(BuiltInRegistries.BLOCK, true);
        }
        var biomes = new MappedRegistry<Biome>(Registries.BIOME, Lifecycle.stable());
        var plains = VanillaRegistries.createLookup().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
        biomes.register(Biomes.PLAINS, plains.value(), Lifecycle.stable());
        var chunk = new ProtoChunk(new ChunkPos(0, 0), UpgradeData.EMPTY,
                LevelHeightAccessor.create(0, 16), biomes, null);
        // a saved part in the legacy encoding, one block east of its parent
        var part = helper.defaultBlockState().setValue(FurniturePartBlock.X, 2);
        var cell = new BlockPos(0, 5, 0);
        // Chunk-local reads wrap X, so this unrelated owner must not be used at X=-1
        chunk.setBlockState(new BlockPos(15, 5, 0), owner, false);
        require(FurnitureFootprint.partShape(chunk, cell, part).isEmpty(), "Missing owner chunk");
        require(FurnitureFootprint.partCollisionShape(chunk, cell, part).isEmpty(), "Missing collision chunk");

        var ownerChunk = new ProtoChunk(new ChunkPos(-1, 0), UpgradeData.EMPTY,
                LevelHeightAccessor.create(0, 16), biomes, null);
        ownerChunk.setBlockState(cell.west(), owner, false);
        ownerChunk.setBlockEntity(new OffsetEntity(cell.west(), owner));
        require(FurnitureFootprint.partShape(ownerChunk, cell, part).bounds().maxX == 0.75, "Cross-chunk outline with offset");
        require(FurnitureFootprint.partCollisionShape(ownerChunk, cell, part).bounds().maxX == 0.5,
                "Cross-chunk collision with offset");

        var parent = new BlockPos(0, 5, 0);
        chunk.setBlockState(parent, owner, false);
        cell = parent.east();
        require(FurnitureFootprint.partShape(chunk, cell, part).bounds().maxX == 0.5, "Local outline");
        require(FurnitureFootprint.partCollisionShape(chunk, cell, part).bounds().maxX == 0.25, "Local collision");
    }

    private static void require(boolean passed, String description) {
        if (!passed) throw new AssertionError(description);
    }

    private static final class OffsetEntity extends BlockEntity implements PlacementOffsetAccess {
        private Vec3 offset = new Vec3(0.25, 0, 0);

        OffsetEntity(BlockPos pos, BlockState state) {
            super(BlockEntityType.CHEST, pos, state);
        }

        @Override
        public Vec3 mdm$getPlacementOffset() {
            return offset;
        }

        @Override
        public void mdm$setPlacementOffset(Vec3 offset) {
            this.offset = offset;
        }
    }

    private static final class TestFurniture extends Block implements MulticellFurniture {
        TestFurniture() {
            super(Properties.of().dynamicShape());
        }

        @Override
        public VoxelShape getFurnitureShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return box(0, 0, 0, 24, 16, 16);
        }

        @Override
        public VoxelShape getFurnitureCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return box(0, 0, 0, 20, 16, 16);
        }
    }
}