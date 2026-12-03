import java.util.Arrays;
import java.util.Random;

// One write-back cache level; ways == numLines is fully associative, ways == 1 is direct mapped.
public class Cache implements MemoryLevel {
    private final String name;
    private final int numLines;
    private final int ways;
    private final int numSets;
    private final CacheLine[] lines;
    private final int[] nextVictim;
    private final MemoryLevel next;
    private final int accessCost;
    private final ReplacementPolicy policy;
    private final Random random = new Random(MemoryConfig.RANDOM_SEED);
    private long accessClock;

    private long cycles;

    // numLines must divide evenly into sets of `ways` lines
    public Cache(String name, int numLines, int ways, MemoryLevel next) {
        this(name, numLines, ways, next, MemoryConfig.POLICY);
    }

    public Cache(String name, int numLines, int ways, MemoryLevel next, ReplacementPolicy policy) {
        if (numLines <= 0 || ways <= 0 || numLines % ways != 0) {
            throw new IllegalArgumentException(name + ": " + numLines + " lines can't be split into " + ways + "-way sets");
        }
        this.name = name;
        this.numLines = numLines;
        this.ways = ways;
        this.next = next;
        this.policy = policy;
        numSets = numLines / ways;
        lines = new CacheLine[numLines]; // set s uses indexes s*ways .. s*ways + ways - 1
        nextVictim = new int[numSets];   // one round-robin counter per set

        for (int i = 0; i < numLines; i++) {
            lines[i] = new CacheLine();
        }
        accessCost = Math.max(1, (int) Math.ceil(numLines * MemoryConfig.LINE_SIZE / (double) MemoryConfig.INTS_PER_CACHE_CYCLE));
    }

    // Hardware calls this on L1: one int at a physical address
    public int load(int address) {
        cycles += accessCost;
        int offset = address % MemoryConfig.LINE_SIZE; // position inside the line
        int base = address - offset; // rounded down to the line boundary
        CacheLine line = getLine(base); // hit, or fill on miss
        return line.data[offset];
    }

    // Same lookup as load, then marks the line dirty
    public void store(int address, int value) {
        cycles += accessCost;
        int offset = address % MemoryConfig.LINE_SIZE;
        int base = address - offset;
        CacheLine line = getLine(base);
        line.data[offset] = value;
        line.dirty = true;
    }

    // The cache above calls this on a miss; returns a copy
    @Override
    public int[] loadLine(int baseAddress) {
        cycles += accessCost;
        CacheLine line = getLine(baseAddress);
        int[] copy = new int[MemoryConfig.LINE_SIZE];
        System.arraycopy(line.data, 0, copy, 0, MemoryConfig.LINE_SIZE);
        return copy;
    }

    // The cache above evicts a dirty line into us
    @Override
    public void storeLine(int baseAddress, int[] value) {
        cycles += accessCost;
        CacheLine line = getLine(baseAddress);
        System.arraycopy(value, 0, line.data, 0, MemoryConfig.LINE_SIZE);
        line.dirty = true;
    }

    // Writes dirty lines one level down; callers flush top-down (L1, L2, L3)
    public void flush() {
        for (CacheLine line : lines) {
            if (line.valid && line.dirty) {
                next.storeLine(line.baseAddress, line.data);
                line.dirty = false;
            }
        }
    }

    // Flushes, then forgets every line and resets the victim counters
    public void clear() {
        this.flush();
        for (CacheLine line : lines) {
            line.valid = false;
            line.dirty = false;
        }
        Arrays.fill(nextVictim, 0);
    }

    // line number wrapped around the number of sets
    private int setIndex(int baseAddress) {
        int lineNumber = baseAddress / MemoryConfig.LINE_SIZE;
        return lineNumber % numSets;
    }

    // the valid line holding baseAddress in its set, or null
    private CacheLine find(int baseAddress) {
        int set = setIndex(baseAddress);
        int start = set * ways;
        for (int i = start; i < start + ways; i++) {
            if (lines[i].valid && lines[i].baseAddress == baseAddress) {
                return lines[i];
            }
        }
        return null;
    }

    private int chooseVictim(int set) {
        int start = set * ways;
        if (policy == ReplacementPolicy.ROUND_ROBIN) {
            int victim = start + nextVictim[set];
            nextVictim[set] = (nextVictim[set] + 1) % ways;
            return victim;
        }
        for (int i = start; i < start + ways; i++) {
            if (!lines[i].valid) {
                return i;
            }
        }
        if (policy == ReplacementPolicy.RANDOM) {
            return start + random.nextInt(ways);
        }
        int victim = start;
        long oldest = lines[start].lastUsed;
        for (int i = start + 1; i < start + ways; i++) {
            if (lines[i].lastUsed < oldest) {
                oldest = lines[i].lastUsed;
                victim = i;
            }
        }
        return victim;
    }

    // Miss: evict the policy's victim (writing it down if dirty), then load the new line
    private CacheLine fill(int baseAddress) {
        CacheLine victim = lines[chooseVictim(setIndex(baseAddress))];

        if (victim.valid && victim.dirty) {
            next.storeLine(victim.baseAddress, victim.data); // before baseAddress is overwritten
        }
        victim.data = next.loadLine(baseAddress);
        victim.baseAddress = baseAddress;
        victim.valid = true;
        victim.dirty = false;

        return victim;
    }

    // hit, or fill on miss
    private CacheLine getLine(int baseAddress) {
        CacheLine line = find(baseAddress);
        if (line == null) {
            line = fill(baseAddress);
        }
        line.lastUsed = ++accessClock;
        return line;
    }

    public long getCycles() {
        return cycles;
    }

    public void resetCycles() {
        cycles = 0;
    }

    public int getAccessCost() {
        return accessCost; // FIX: was return 0 (a stub), so the timing report showed every cache costing 0
    }

    public long transistorCount() {
        return TransistorCost.cacheCost(numLines, ways, MemoryConfig.LINE_SIZE, policy);
    }
}
