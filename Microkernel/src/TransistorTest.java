public class TransistorTest {
    public static void main(String[] args) {
        expect("log2(8)", TransistorCost.log2(8), 3);
        expect("log2(256)", TransistorCost.log2(256), 8);
        try {
            TransistorCost.log2(6);
            System.out.println("log2(6) throws FAIL: no exception");
        } catch (IllegalArgumentException e) {
            System.out.println("log2(6) throws PASS");
        }

        expect("ceilLog2(1)", TransistorCost.ceilLog2(1), 0);
        expect("ceilLog2(3)", TransistorCost.ceilLog2(3), 2);
        expect("ceilLog2(8)", TransistorCost.ceilLog2(8), 3);

        expect("L1 round robin", TransistorCost.cacheCost(8, 8, 8, ReplacementPolicy.ROUND_ROBIN), 13776 + 696 + 18);
        expect("L1 LRU", TransistorCost.cacheCost(8, 8, 8, ReplacementPolicy.LRU), 13776 + 696 + 144);
        expect("L1 random", TransistorCost.cacheCost(8, 8, 8, ReplacementPolicy.RANDOM), 13776 + 696);
        expect("TLB 2 entries", TransistorCost.tlbCost(2, 256), 588 + 144 + 6);

        long[] t = Hardware.getInstance().transistorCounts();
        expect("Hardware L1", t[0], 14490);
        expect("Hardware L2", t[1], 55374);
        expect("Hardware L3", t[2], 110295);
        expect("Hardware TLB", t[3], 738);
        expect("Hardware total", t[0] + t[1] + t[2] + t[3], 180897);

        System.out.println(Hardware.getInstance().transistorReport());
    }

    private static void expect(String name, long actual, long expected) {
        System.out.println(name + (actual == expected ? " PASS" : " FAIL: got " + actual + ", expected " + expected));
    }
}
