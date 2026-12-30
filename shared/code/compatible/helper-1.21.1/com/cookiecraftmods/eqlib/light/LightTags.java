package com.cookiecraftmods.eqlib.light;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

final class LightTags {
    private static final TagKey<Block> SWITCH = tag("light_switches");
    private static final TagKey<Block> SOURCE = tag("light_sources");

    private static TagKey<Block> tag(String name) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("eqlib", name));
    }

    static boolean control(BlockState state) { return state.is(SWITCH); }
    static boolean source(BlockState state) { return state.is(SOURCE); }

    static void message(Player player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }
}
