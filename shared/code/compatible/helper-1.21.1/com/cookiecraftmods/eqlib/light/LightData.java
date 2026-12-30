package com.cookiecraftmods.eqlib.light;

import com.cookiecraftmods.eqlib.core.light.LightBindings;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;

final class LightData extends SavedData {
    private static final String ID = "eqlib_light_bindings";
    private final LightBindings bindings;

    private LightData(CompoundTag tag) {
        bindings = new LightBindings(tag.getLongArray("links"), this::setDirty);
    }

    static LightBindings get(ServerLevel level) {
        return get(level.getDataStorage());
    }

    static LightBindings get(DimensionDataStorage storage) {
        // vanilla can't reload our links if the data fixer is null
        SavedData.Factory<LightData> factory = new SavedData.Factory<>(
                () -> new LightData(new CompoundTag()), (tag, lookup) -> new LightData(tag),
                DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
        return storage.computeIfAbsent(factory, ID).bindings;
    }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        tag.putLongArray("links", bindings.save());
        return tag;
    }
}
