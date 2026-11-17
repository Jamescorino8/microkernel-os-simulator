import java.util.Arrays;

// Standalone test for Cache
public class CacheTest {
    // between the cache and MainMemory. Passes every call through, and counts storeLine calls
    // so tests can prove a dirty line was (or wasn't) written back.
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

        // Test 3: base 16 maps to the same set as 0, so loading it evicts dirty line 0, which must be written down first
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

    // 4 lines that could collide if a direct-mapped cache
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

    //  two lines share a set; a third evicts the OLDEST way (round-robin), not a random one.
    private static void testTwoWayRoundRobin() {
        CountingMemory counter = new CountingMemory(new MainMemory());
        Cache cache = new Cache("2way", 4, 2, counter); // 2 sets of 2

        cache.load(0);
        cache.load(16);

        cache.load(0);
        cache.load(16);

        cache.load(32);
        cache.load(16);

        cache.load(0);
        check("2-way round-robin victim", counter.loadCount == 4);
    }

    // Full hierarchy with the real sizes: write a range bigger than L3 through L1, read it all back,
    // then flush top-down and prove memory has every value.
    private static void testChain() {
        MainMemory mem = new MainMemory();
        Cache l3 = new Cache("L3", MemoryConfig.L3_LINES, MemoryConfig.L3_WAYS, mem);
        Cache l2 = new Cache("L2", MemoryConfig.L2_LINES, MemoryConfig.L2_WAYS, l3);
        Cache l1 = new Cache("L1", MemoryConfig.L1_LINES, MemoryConfig.L1_WAYS, l2);
        int range = 2 * MemoryConfig.L3_LINES * MemoryConfig.LINE_SIZE;
        boolean readBackOk = true;
        boolean memoryStale = false;
        boolean memoryOk = true;
        boolean afterClearOk = true;

        // write every address once, through L1
        for (int addr = 0; addr < range; addr++) {
            l1.store(addr, addr * 3 + 1);
        }

        // Test 1: write-back means the most recent lines are still only in the caches, so memory is behind.
        for (int addr = 0; addr < range; addr += MemoryConfig.LINE_SIZE) {
            if (!Arrays.equals(mem.loadLine(addr), expectedLine(addr))) {
                memoryStale = true;
            }
        }
        check("memory stale before flush", memoryStale);

        // Test 2: flushing top-down pushes every dirty line all the way to memory.
        l1.flush();
        l2.flush();
        l3.flush();
        for (int addr = 0; addr < range; addr += MemoryConfig.LINE_SIZE) {
            if (!Arrays.equals(mem.loadLine(addr), expectedLine(addr))) {
                memoryOk = false;
            }
        }
        check("flush reaches memory", memoryOk);

        // Test 3: every value written through L1 reads back through L1
        for (int addr = 0; addr < range; addr++) {
            if (l1.load(addr) != addr * 3 + 1) {
                readBackOk = false;
            }
        }
        check("chain read-back", readBackOk);

        // Test 4: after clearing, every load misses all the way to memory and still gets the right values
        l1.clear();
        l2.clear();
        l3.clear();
        for (int addr = 0; addr < range; addr++) {
            if (l1.load(addr) != addr * 3 + 1) {
                afterClearOk = false;
            }
        }
        check("clear then reload from memory", afterClearOk);
    }

    // The values testChain writes for the line starting at base: address a holds a * 3 + 1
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
        testChain();
    }
}
