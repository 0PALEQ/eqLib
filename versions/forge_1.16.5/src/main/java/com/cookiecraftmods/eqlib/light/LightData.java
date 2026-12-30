package com.cookiecraftmods.eqlib.light;

import com.cookiecraftmods.eqlib.core.light.LightBindings;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.storage.WorldSavedData;

final class LightData extends WorldSavedData {
    private static final String ID = "eqlib_light_bindings";
    private LightBindings bindings;

    private LightData() {
        super(ID);
        load(new CompoundNBT());
    }

    @Override public void load(CompoundNBT tag) {
        bindings = new LightBindings(tag.getLongArray("links"), this::setDirty);
    }

    static LightBindings get(ServerWorld level) {
        return level.getDataStorage().computeIfAbsent(LightData::new, ID).bindings;
    }

    @Override public CompoundNBT save(CompoundNBT tag) {
        tag.putLongArray("links", bindings.save());
        return tag;
    }
}
