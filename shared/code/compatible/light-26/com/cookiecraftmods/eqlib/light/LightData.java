package com.cookiecraftmods.eqlib.light;

import com.cookiecraftmods.eqlib.core.light.LightBindings;
import com.mojang.serialization.Codec;
import java.util.Arrays;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

final class LightData extends SavedData {
    private static final Codec<LightData> CODEC = Codec.LONG_STREAM.xmap(
            links -> new LightData(links.toArray()), data -> Arrays.stream(data.bindings.save()))
            .fieldOf("links").codec();
    private static final SavedDataType<LightData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath("eqlib", "light_bindings"), () -> new LightData(new long[0]),
            CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    private final LightBindings bindings;

    private LightData(long[] pairs) {
        bindings = new LightBindings(pairs, this::setDirty);
    }

    static LightBindings get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE).bindings;
    }
}
