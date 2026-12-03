import java.util.Arrays;

public class CacheTest {
    // Passes calls through to the real memory, counting them
    private static class CountingMemory implements MemoryLevel {

        private final MemoryLevel inner;
        int storeCount;
        int loadCount;

        public CountingMemory(MemoryLevel inner) {
            this.inner = inner;
        }

        @Override
        public int[] loadLine(int baseAddress) {
            loadCount++;
            return inner.loadLine(baseAddress);
        }

        @Override
        public void storeLine(int baseAddress, int[] value) {
            storeCount++;
            inner.storeLine(baseAddress, value);
        }
    }

    private static void testDirectMapped() {
        MainMemory mem = new MainMemory();
        CountingMemory counter = new CountingMemory(mem);
        Cache cache = new Cache("test", 2, 1, counter);

        // Test 1: a stored value reads back from the cache
        cache.store(0, 42);
        check("hit after store", cache.load(0) == 42);

        // Test 2: memory still has the old value after write-back
        check("memory not updated yet", mem.loadLine(0)[0] == 0);

        // Test 3: base 16 shares a set with 0, so loading it evicts dirty line 0
        cache.load(16);
        check("dirty line written back on evict", counter.storeCount == 1 && mem.loadLine(0)[0] == 42);

        // Test 4: line 0 comes back from memory with the written-back value
        check("refill after evict", cache.load(0) == 42);

        // Test 5: line 0 is clean now, so evicting it again must NOT write anything
        int before = counter.storeCount;
        cache.load(16);
        check("clean line not written back", counter.storeCount == before);

        // Test 6: base 8 is in set 1
        cache.store(8, 7);
        cache.load(0);
        cache.load(16);
        check("sets don't evict each other", cache.load(8) == 7 && counter.storeCount == before);
    }

    // 4 lines that would collide in a direct-mapped cache all fit
    private static void testFullyAssociative() {
        CountingMemory counter = new CountingMemory(new MainMemory());
        Cache cache = new Cache("fa", 4, 4, counter); // 4 lines 4 ways, 1 set

        cache.load(0);
        cache.load(32);
        cache.load(64);
        cache.load(96);
        cache.load(0);
        cache.load(32);
        cache.load(64);
        cache.load(96);
        check("Fully associative holds colliding lines", counter.loadCount == 4);
    }

    // a third line in a full 2-way set evicts the oldest way
    private static void testTwoWayRoundRobin() {
        CountingMemory counter = new CountingMemory(new MainMemory());
        Cache cache = new Cache("2way", 4, 2, counter, ReplacementPolicy.ROUND_ROBIN); // 2 sets of 2

        cache.load(0);
        cache.load(16);

        cache.load(0);
        cache.load(16);

        cache.load(32);
        cache.load(16);

        cache.load(0);
        check("2-way round-robin victim", counter.loadCount == 4);
    }

    private static void testLru() {
        CountingMemory counter = new CountingMemory(new MainMemory());
        Cache cache = new Cache("lru", 4, 2, counter, ReplacementPolicy.LRU);

        cache.load(0);
        cache.load(16);
        cache.load(0);
        cache.load(32);
        cache.load(0);
        check("LRU evicts least recently used", counter.loadCount == 3);
    }

    private static void testRandomFillsEmptyFirst() {
        CountingMemory counter = new CountingMemory(new MainMemory());
        Cache cache = new Cache("random", 4, 4, counter, ReplacementPolicy.RANDOM);

        for (int pass = 0; pass < 2; pass++) {
            cache.load(0);
            cache.load(32);
            cache.load(64);
            cache.load(96);
        }
        check("random fills empty lines first", counter.loadCount == 4);
    }

    // Real-size L1 -> L2 -> L3 chain over a range bigger than L3
    private static void testChain() {
        MainMemory mem = new MainMemory();
        MemoryLevel below = mem;
        Cache l3 = MemoryConfig.L3_SIZE == 0 ? null : new Cache("L3", MemoryConfig.L3_LINES, MemoryConfig.L3_WAYS, below);
        if (l3 != null) {
            below = l3;
        }
        Cache l2 = MemoryConfig.L2_SIZE == 0 ? null : new Cache("L2", MemoryConfig.L2_LINES, MemoryConfig.L2_WAYS, below);
        if (l2 != null) {
            below = l2;
        }
        Cache l1 = new Cache("L1", MemoryConfig.L1_LINES, MemoryConfig.L1_WAYS, below);
        int range = Math.min(2 * (MemoryConfig.L1_SIZE + MemoryConfig.L2_SIZE + MemoryConfig.L3_SIZE), MemoryConfig.MEMORY_SIZE);
        boolean readBackOk = true;
        boolean memoryStale = false;
        boolean memoryOk = true;
        boolean afterClearOk = true;

        // write every address once, through L1
        for (int addr = 0; addr < range; addr++) {
            l1.store(addr, addr * 3 + 1);
        }

        // Test 1: write-back leaves memory behind the caches
        for (int addr = 0; addr < range; addr += MemoryConfig.LINE_SIZE) {
            if (!Arrays.equals(mem.loadLine(addr), expectedLine(addr))) {
                memoryStale = true;
            }
        }
        check("memory stale before flush", memoryStale);

        // Test 2: top-down flush reaches memory
        l1.flush();
        if (l2 != null) {
            l2.flush();
        }
        if (l3 != null) {
            l3.flush();
        }
        for (int addr = 0; addr < range; addr += MemoryConfig.LINE_SIZE) {
            if (!Arrays.equals(mem.loadLine(addr), expectedLine(addr))) {
                memoryOk = false;
            }
        }
        check("flush reaches memory", memoryOk);

        // Test 3: every value reads back through L1
        for (int addr = 0; addr < range; addr++) {
            if (l1.load(addr) != addr * 3 + 1) {
                readBackOk = false;
            }
        }
        check("chain read-back", readBackOk);

        // Test 4: after clear, every load refills from memory
        l1.clear();
        if (l2 != null) {
            l2.clear();
        }
        if (l3 != null) {
            l3.clear();
        }
        for (int addr = 0; addr < range; addr++) {
            if (l1.load(addr) != addr * 3 + 1) {
                afterClearOk = false;
            }
        }
        check("clear then reload from memory", afterClearOk);
    }

    // expected line at base: address a holds a * 3 + 1
    private static int[] expectedLine(int base) {
        int[] expected = new int[MemoryConfig.LINE_SIZE];
        for (int i = 0; i < MemoryConfig.LINE_SIZE; i++) {
            expected[i] = (base + i) * 3 + 1;
        }
        return expected;
    }

    private static void check(String name, boolean passed) {
        if (passed) System.out.println(name + " PASS");
        else System.out.println(name + " FAIL");
    }

    public static void main(String[] args) {
        testDirectMapped();
        testFullyAssociative();
        testTwoWayRoundRobin();
        testLru();
        testRandomFillsEmptyFirst();
        testChain();
    }
}
