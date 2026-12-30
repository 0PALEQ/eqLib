package com.cookiecraftmods.eqlib.light;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.DimensionDataStorage;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class LightScenarios implements FabricGameTest {
    private static void click(ServerPlayer player, BlockPos pos, boolean sneak) {
        player.setShiftKeyDown(sneak);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        var result = player.gameMode.useItemOn(player, player.serverLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
        if (!result.consumesAction()) throw new AssertionError("Click ignored at " + pos);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void bindAndReplace(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        var level = helper.getLevel();
        var control = helper.absolutePos(new BlockPos(2, 2, 2));
        var lamp = control.east();
        level.setBlockAndUpdate(control, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(lamp, Blocks.REDSTONE_LAMP.defaultBlockState());
        click(player, control, true);
        click(player, lamp, true);
        level.getDataStorage().save();
        var server = level.getServer();
        var dataDir = server.getWorldPath(LevelResource.ROOT).resolve("data").toFile();
        var reopened = new DimensionDataStorage(dataDir, server.getFixerUpper(), level.registryAccess());
        var pairs = LightData.get(reopened).save();
        helper.assertTrue(pairs.length == 2 && pairs[0] == control.asLong() && pairs[1] == lamp.asLong(),
                "The saved link did not survive reloading the dimension data");
        click(player, control, false);
        helper.assertTrue(level.getBlockState(lamp).getValue(BlockStateProperties.LIT), "Lamp did not light");
        click(player, control, false);
        helper.assertTrue(!level.getBlockState(lamp).getValue(BlockStateProperties.LIT), "Lamp stayed on");
        level.removeBlock(lamp, false);
        level.setBlockAndUpdate(lamp, Blocks.REDSTONE_LAMP.defaultBlockState());
        click(player, control, false);
        helper.assertTrue(!level.getBlockState(lamp).getValue(BlockStateProperties.LIT), "Replacement inherited a link");
        helper.succeed();
    }
}
