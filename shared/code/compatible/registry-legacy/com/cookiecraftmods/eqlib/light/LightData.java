package com.cookiecraftmods.eqlib.light;

import com.cookiecraftmods.eqlib.core.light.LightBindings;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

final class LightData extends SavedData {
    private static final String ID = "eqlib_light_bindings";
    private final LightBindings bindings;

    private LightData(CompoundTag tag) {
        bindings = new LightBindings(tag.getLongArray("links"), this::setDirty);
    }

    static LightBindings get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(LightData::new, () -> new LightData(new CompoundTag()), ID).bindings;
    }

    @Override public CompoundTag save(CompoundTag tag) {
        tag.putLongArray("links", bindings.save());
        return tag;
    }
}
