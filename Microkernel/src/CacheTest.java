// Standalone test for Cache
public class CacheTest {
    // between the cache and MainMemory. Passes every call through, and counts storeLine calls
    // so tests can prove a dirty line was (or wasn't) written back.
    private static class CountingMemory implements MemoryLevel {

        private final MemoryLevel inner;
        int storeCount;

        public CountingMemory(MemoryLevel inner) {
            this.inner = inner;
        }

        @Override
        public int[] loadLine(int baseAddress) {
            return inner.loadLine(baseAddress);
        }

        @Override
        public void storeLine(int baseAddress, int[] value) {
            storeCount++;
            inner.storeLine(baseAddress, value);
        }
    }

    public static void main(String[] args) {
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

    private static void check(String name, boolean passed) {
        if (passed) System.out.println(name + " PASS");
        else System.out.println(name + " FAIL");
    }
}
