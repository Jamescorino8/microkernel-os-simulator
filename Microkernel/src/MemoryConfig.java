// Hardware sizes for the simulated machine.
public class MemoryConfig {
    public static final int LINE_SIZE = 8;
    public static final int PAGE_SIZE = 256;
    public static final int NUM_PAGES = 64;
    public static final int MEMORY_SIZE = NUM_PAGES * PAGE_SIZE;

    // Cache Geometry: Lines per cache and lines per set
    public static final int L1_LINES = 8;
    public static final int L1_WAYS = L1_LINES; // One set holding every line
    public static final int L2_LINES = 32;
    public static final int L2_WAYS = 2; // 2 ways; 16 sets
    public static final int L3_LINES = 64;
    public static final int L3_WAYS = 1; // 64 sets
    public static final int TLB_SIZE = 2;

    // Timing
    public static final int MEMORY_CYCLES = 200; // every loadLine/storeLine on MainMemory
    public static final int TLB_MISS_CYCLES = 200; // one memory access to refill from the mapping table
    public static final int INTS_PER_CACHE_CYCLE = 100; // cache access cost = ceil(cache ints / 100)

    // Transistor Cost
    public static final int ADDRESS_BITS = 32;
    public static final int INT_BITS = 32;
    public static final int TRANSISTORS_PER_STORED_BIT = 6;
    public static final int TRANSISTORS_PER_COMPARED_BIT = 3;
}
