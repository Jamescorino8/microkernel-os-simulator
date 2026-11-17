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
}
