package com.cookiecraftmods.eqlib.light;

import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TranslationTextComponent;

final class LightTags {
    private static final ResourceLocation SWITCH = new ResourceLocation("eqlib", "light_switches");
    private static final ResourceLocation SOURCE = new ResourceLocation("eqlib", "light_sources");

    static boolean control(BlockState state) { return matches(state, SWITCH); }
    static boolean source(BlockState state) { return matches(state, SOURCE); }

    private static boolean matches(BlockState state, ResourceLocation id) {
        net.minecraft.tags.ITag<net.minecraft.block.Block> tag = BlockTags.getAllTags().getTag(id);
        return tag != null && state.is(tag);
    }

    static void message(PlayerEntity player, String key) {
        player.displayClientMessage(new TranslationTextComponent(key), true);
    }
}
