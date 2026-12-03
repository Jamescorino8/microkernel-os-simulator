// Hardware sizes for the simulated machine.
public class MemoryConfig {
    public static final int LINE_SIZE = Integer.getInteger("line.size", 8);
    public static final int PAGE_SIZE = 256;
    public static final int NUM_PAGES = 64;
    public static final int MEMORY_SIZE = NUM_PAGES * PAGE_SIZE;

    // Cache sizes are in ints; size 0 removes L2 or L3, ways 0 means fully associative
    public static final int L1_SIZE = Integer.getInteger("l1.size", 64);
    public static final int L1_LINES = L1_SIZE / LINE_SIZE;
    public static final int L1_WAYS = resolveWays(Integer.getInteger("l1.ways", 0), L1_LINES);
    public static final int L2_SIZE = Integer.getInteger("l2.size", 256);
    public static final int L2_LINES = L2_SIZE / LINE_SIZE;
    public static final int L2_WAYS = resolveWays(Integer.getInteger("l2.ways", 2), L2_LINES);
    public static final int L3_SIZE = Integer.getInteger("l3.size", 512);
    public static final int L3_LINES = L3_SIZE / LINE_SIZE;
    public static final int L3_WAYS = resolveWays(Integer.getInteger("l3.ways", 1), L3_LINES);
    public static final int TLB_SIZE = Integer.getInteger("tlb.size", 2);
    public static final ReplacementPolicy POLICY = ReplacementPolicy.valueOf(System.getProperty("policy", "ROUND_ROBIN"));
    public static final long RANDOM_SEED = 412;
    public static final long QUANTUM_MS = Integer.getInteger("quantum.ms", 100);

    // Timing
    public static final int MEMORY_CYCLES = 200; // every loadLine/storeLine on MainMemory
    public static final int TLB_MISS_CYCLES = 200; // one memory access to refill from the mapping table
    public static final int INTS_PER_CACHE_CYCLE = 100; // cache access cost = ceil(cache ints / 100)

    // Transistor Cost
    public static final int ADDRESS_BITS = 32;
    public static final int INT_BITS = 32;
    public static final int TRANSISTORS_PER_STORED_BIT = 6;
    public static final int TRANSISTORS_PER_COMPARED_BIT = 3;

    static {
        if (LINE_SIZE <= 0 || Integer.bitCount(LINE_SIZE) != 1 || PAGE_SIZE % LINE_SIZE != 0) {
            throw new IllegalArgumentException("line.size must be a power of two that divides " + PAGE_SIZE + ": " + LINE_SIZE);
        }
        if (L1_SIZE <= 0) {
            throw new IllegalArgumentException("l1.size must be positive: " + L1_SIZE);
        }
        checkSize("l1.size", L1_SIZE);
        checkSize("l2.size", L2_SIZE);
        checkSize("l3.size", L3_SIZE);
        if (TLB_SIZE < 1) {
            throw new IllegalArgumentException("tlb.size must be at least 1: " + TLB_SIZE);
        }
        if (QUANTUM_MS < 1) {
            throw new IllegalArgumentException("quantum.ms must be at least 1: " + QUANTUM_MS);
        }
    }

    private MemoryConfig() {
    }

    private static int resolveWays(int ways, int lines) {
        return ways == 0 ? lines : ways;
    }

    private static void checkSize(String key, int size) {
        if (size < 0 || size % LINE_SIZE != 0) {
            throw new IllegalArgumentException(key + " must be a non-negative multiple of line.size: " + size);
        }
    }

    public static String describe() {
        return "line=" + LINE_SIZE
                + " L1=" + cacheText(L1_SIZE, L1_WAYS)
                + " L2=" + cacheText(L2_SIZE, L2_WAYS)
                + " L3=" + cacheText(L3_SIZE, L3_WAYS)
                + " tlb=" + TLB_SIZE
                + " policy=" + POLICY
                + " quantum=" + QUANTUM_MS + "ms";
    }

    public static String csvHeader() {
        return "line,l1_size,l1_ways,l2_size,l2_ways,l3_size,l3_ways,tlb,policy,quantum_ms";
    }

    public static String csvValues() {
        return LINE_SIZE + "," + L1_SIZE + "," + L1_WAYS + "," + L2_SIZE + "," + (L2_SIZE == 0 ? 0 : L2_WAYS)
                + "," + L3_SIZE + "," + (L3_SIZE == 0 ? 0 : L3_WAYS) + "," + TLB_SIZE + "," + POLICY + "," + QUANTUM_MS;
    }

    private static String cacheText(int size, int ways) {
        return size == 0 ? "removed" : size + "/" + ways + "w";
    }
}
