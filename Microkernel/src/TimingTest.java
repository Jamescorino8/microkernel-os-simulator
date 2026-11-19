import java.util.Arrays;

// Standalone test for the timing counters: a known access sequence must produce hand-computed cycle totals.
// Expected values assume the default config: L1 cost 1, L2 cost 3, L3 cost 6, memory 200, TLB miss 200.
public class TimingTest {
    public static void main(String[] args) throws MemoryAccessViolation {
        Hardware hw = Hardware.getInstance();
        Mapping[] one = {new Mapping(0, 0)};

        hw.remap(one);
        hw.resetTiming(); // don't count the setup remap

        // {L1, L2, L3, memory, TLB}
        hw.load(0); // TLB miss, then a miss at every level down to memory
        expect("cold load", hw, 1, 3, 6, 200, 200);

        hw.load(1); // TLB hit, L1 hit (same line)
        expect("hit in L1", hw, 2, 3, 6, 200, 200);

        hw.store(2, 5); // L1 hit, line now dirty
        expect("store hit", hw, 3, 3, 6, 200, 200);

        // the dirty line is flushed L1 -> L2 (+3), L2 -> L3 (+6), L3 -> memory (+200); each level already holds it
        hw.remap(one);
        expect("remap flushes dirty line", hw, 3, 6, 12, 400, 200);

        System.out.println(hw.timingReport());
    }

    private static void expect(String name, Hardware hw, long... expected) {
        long[] actual = hw.cycleCounts();
        boolean passed = Arrays.equals(actual, expected);
        System.out.println(name + (passed ? " PASS" : " FAIL: got " + Arrays.toString(actual)));
    }
}
