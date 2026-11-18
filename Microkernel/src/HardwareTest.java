// Standalone test for Hardware: hand-made mappings, no kernel.
public class HardwareTest {
    public static void main(String[] args) throws MemoryAccessViolation {
        int P = MemoryConfig.PAGE_SIZE;
        Hardware hw = Hardware.getInstance();
        Mapping[] setA = {new Mapping(0, 5 * P), new Mapping(P, 9 * P)};
        Mapping[] setB = {new Mapping(0, 7 * P)}; // same virtual page 0 as A, different physical page

        check("singleton", Hardware.getInstance() == hw);

        // must run before any remap: no mappings installed yet
        boolean threwNoMap = false;
        try {
            hw.load(0);
        } catch (MemoryAccessViolation e) {
            threwNoMap = true;
        }
        check("no mappings to violation", threwNoMap);

        hw.remap(setA);
        hw.store(10, 111);
        check("load after store", hw.load(10) == 111);

        hw.store(P + 3, 222);
        check("second page", hw.load(P + 3) == 222);

        // remap flushes dirty lines to memory before clearing, so nothing is lost
        hw.remap(setA);
        check("data survives remap", hw.load(10) == 111 && hw.load(P + 3) == 222);

        hw.remap(setB);
        check("B sees its own page", hw.load(10) == 0);

        hw.store(10, 333);
        hw.remap(setA);
        check("A unaffected by B", hw.load(10) == 111);

        boolean threwUnmapped = false;
        try {
            hw.load(2 * P);
        } catch (MemoryAccessViolation e) {
            threwUnmapped = true;
        }
        check("unmapped page to violation", threwUnmapped);

        boolean threwNegative = false;
        try {
            hw.load(-1);
        } catch (MemoryAccessViolation e) {
            threwNegative = true;
        }
        check("negative to violation", threwNegative);

        // after a remap the TLB is empty: first touch of each page misses, repeats hit
        hw.remap(setA);
        int before = hw.getTlbMisses();
        hw.load(0);
        hw.load(P);
        hw.load(1);
        hw.load(P + 1);
        check("TLB hits after first touch", hw.getTlbMisses() - before == 2);
    }

    private static void check(String name, boolean passed) {
        if (passed) System.out.println(name + " PASS");
        else System.out.println(name + " FAIL");
    }
}
