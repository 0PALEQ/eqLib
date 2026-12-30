package com.cookiecraftmods.eqlib.core.light;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

// each dimension saves its own links, but forgets unfinished selections
public final class LightBindings {
    public enum Result { SELECTED, CANCELLED, SELECT_FIRST, LINKED, UNLINKED, INVALID, UNAVAILABLE, UNBOUND, ON, OFF }

    public interface Access {
        boolean accessible(long pos);
        boolean isSwitch(long pos);
        // null if the lamp is gone or can't be switched anymore
        Boolean lit(long pos);
        void setLight(long pos, boolean on);
        void setSwitch(long pos, boolean on);
    }

    private static final class Selection {
        final long pos;
        final long expires;

        Selection(long pos, long tick) {
            this.pos = pos;
            this.expires = tick + 20 * 60;
        }
    }

    private final Map<Object, Selection> pending = new WeakHashMap<>();
    private final Map<Long, Set<Long>> lights = new HashMap<>();
    private final Map<Long, Set<Long>> switches = new HashMap<>();
    private final Runnable dirty;

    public LightBindings(long[] pairs, Runnable dirty) {
        this.dirty = dirty;
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            if (pairs[i] != pairs[i + 1]) link(pairs[i], pairs[i + 1]);
        }
    }

    public long[] save() {
        long[] pairs = new long[lights.values().stream().mapToInt(Set::size).sum() * 2];
        int i = 0;
        for (Map.Entry<Long, Set<Long>> entry : lights.entrySet()) {
            for (long lamp : entry.getValue()) {
                pairs[i++] = entry.getKey();
                pairs[i++] = lamp;
            }
        }
        return pairs;
    }

    private void link(long control, long lamp) {
        lights.computeIfAbsent(control, key -> new LinkedHashSet<>()).add(lamp);
        switches.computeIfAbsent(lamp, key -> new LinkedHashSet<>()).add(control);
    }

    private void unlink(long control, long lamp) {
        Set<Long> targets = lights.get(control);
        if (targets == null || !targets.remove(lamp)) return;
        if (targets.isEmpty()) lights.remove(control);
        Set<Long> owners = switches.get(lamp);
        owners.remove(control);
        if (owners.isEmpty()) switches.remove(lamp);
        dirty.run();
    }

    public void forget(long pos) {
        pending.values().removeIf(selection -> selection.pos == pos);
        if (lights.containsKey(pos)) {
            for (long lamp : new ArrayList<>(lights.get(pos))) unlink(pos, lamp);
        }
        if (switches.containsKey(pos)) {
            for (long control : new ArrayList<>(switches.get(pos))) unlink(control, pos);
        }
    }

    public Result use(Access world, Object player, long tick, long pos, boolean sneaking) {
        if (!world.accessible(pos)) return Result.UNAVAILABLE;
        Selection selection = pending.remove(player);
        if (selection != null && tick >= selection.expires) selection = null;

        if (world.isSwitch(pos)) {
            if (!sneaking) return toggle(world, pos);
            if (selection != null && selection.pos == pos) return Result.CANCELLED;
            pending.put(player, new Selection(pos, tick));
            return Result.SELECTED;
        }

        if (selection == null) return Result.SELECT_FIRST;
        long control = selection.pos;
        if (!world.accessible(control) || !world.isSwitch(control)) return Result.UNAVAILABLE;
        if (world.lit(pos) == null) return Result.INVALID;
        if (lights.containsKey(control) && lights.get(control).contains(pos)) {
            unlink(control, pos);
            return Result.UNLINKED;
        }
        link(control, pos);
        dirty.run();
        return Result.LINKED;
    }

    private Result toggle(Access world, long control) {
        if (!lights.containsKey(control)) return Result.UNBOUND;
        // switching one lamp can break another, so work on a copy
        ArrayList<Long> targets = new ArrayList<>();
        boolean on = false;
        for (long lamp : new ArrayList<>(lights.get(control))) {
            if (!world.accessible(lamp)) continue;
            Boolean lit = world.lit(lamp);
            if (lit == null) {
                unlink(control, lamp);
                continue;
            }
            targets.add(lamp);
            if (!lit) on = true;
        }
        if (targets.isEmpty()) return Result.UNAVAILABLE;
        for (long lamp : targets) {
            if (world.accessible(lamp) && Boolean.valueOf(!on).equals(world.lit(lamp))) {
                world.setLight(lamp, on);
            }
        }
        if (world.isSwitch(control)) world.setSwitch(control, on);
        return on ? Result.ON : Result.OFF;
    }
}
