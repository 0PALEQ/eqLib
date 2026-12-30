import com.cookiecraftmods.eqlib.core.light.LightBindings;
import static com.cookiecraftmods.eqlib.core.light.LightBindings.Result.*;

import java.util.HashMap;
import java.util.Map;

// runs without Minecraft
public final class LightBindingsTest implements LightBindings.Access {
    private final Map<Long, Boolean> lamps = new HashMap<>();
    private final Object a = new Object(), b = new Object();
    private long blocked = -1;
    private int saves;
    private boolean indicator;
    private LightBindings links = new LightBindings(new long[0], () -> saves++);

    public boolean accessible(long pos) { return pos != blocked; }
    public boolean isSwitch(long pos) { return pos == 1 || pos == 2; }
    public Boolean lit(long pos) {
        if (!accessible(pos)) throw new AssertionError("Read of unloaded or protected lamp");
        return lamps.get(pos);
    }
    public void setLight(long pos, boolean on) {
        if (!accessible(pos)) throw new AssertionError("Write to unloaded or protected lamp");
        lamps.put(pos, on);
    }
    public void setSwitch(long pos, boolean on) { indicator = on; }

    private void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    private void pair(long control, long lamp, LightBindings.Result expected) {
        check(links.use(this, a, 0, control, true) == SELECTED);
        check(links.use(this, a, 1, lamp, true) == expected);
    }

    private void run() {
        lamps.put(3L, false);
        lamps.put(4L, true);
        check(links.use(this, a, 0, 1, true) == SELECTED);
        check(links.use(this, b, 0, 2, true) == SELECTED);
        check(links.use(this, a, 1, 3, true) == LINKED);
        check(links.use(this, b, 1, 4, true) == LINKED);
        check(links.use(this, a, 2, 1, false) == ON && indicator && lit(3));
        check(links.use(this, b, 2, 2, false) == OFF && !indicator && !lit(4) && lit(3));
        pair(1, 4, LINKED);
        pair(1, 5, INVALID);
        check(saves == 3);

        links.use(this, b, 3, 1, true);
        links = new LightBindings(links.save(), () -> saves++);
        check(links.use(this, b, 4, 3, true) == SELECT_FIRST);
        check(links.use(this, a, 4, 1, false) == ON && lit(3) && lit(4));
        blocked = 4;
        check(links.use(this, a, 5, 1, false) == OFF && !lit(3));
        check(links.use(this, a, 5, 2, false) == UNAVAILABLE);
        blocked = -1;
        check(links.use(this, a, 6, 2, false) == OFF && !lit(4));
        pair(1, 4, UNLINKED);
        check(links.use(this, a, 7, 1, false) == ON && lit(3) && !lit(4));
        pair(1, 4, LINKED);
        links.forget(4);
        check(links.use(this, a, 8, 2, false) == UNBOUND);
        check(links.save().length == 2);

        links.use(this, a, 9, 1, true);
        check(links.use(this, a, 10, 1, true) == CANCELLED);
        links.use(this, a, 11, 1, true);
        check(links.use(this, a, 1211, 3, true) == SELECT_FIRST);
        links.use(this, a, 1212, 1, true);
        links.forget(1);
        check(links.use(this, a, 1213, 3, true) == SELECT_FIRST && links.save().length == 0);
        pair(1, 3, LINKED);
        lamps.remove(3L);
        check(links.use(this, a, 1, 1, false) == UNAVAILABLE && links.save().length == 0);
        System.out.println("Light binding regression tests passed");
    }

    public static void main(String[] args) {
        new LightBindingsTest().run();
    }
}
