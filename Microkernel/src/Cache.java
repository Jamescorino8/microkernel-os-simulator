import java.util.Arrays;

// One cache level. The same class is L1, L2 and L3; only the shape differs:
//   ways == numLines -> fully associative (L1: 8 lines, any base address can be in any line)
//   ways == 1        -> direct mapped     (L3: 64 lines, each base address has exactly one line)
//   otherwise        -> N-way set assoc.  (L2: 32 lines, 2-way, each base address can be in one of 2 lines)
// Write-back: stores only mark the line dirty; the level below is updated when a dirty line is evicted.
public class Cache implements MemoryLevel {
    private final String name;
    private final int numLines;
    private final int ways;
    private final int numSets;
    private final CacheLine[] lines;
    private final int[] nextVictim;
    private final MemoryLevel next;
    private final int accessCost;

    private long cycles;

    // Builds an empty cache of numLines lines grouped into sets of `ways` lines, sitting on top of `next`.
    // numLines must divide evenly into sets.
    public Cache(String name, int numLines, int ways, MemoryLevel next) {
        if (ways <= 0 || numLines % ways != 0) {
            throw new IllegalArgumentException(name + ": " + numLines + " lines can't be split into " + ways + "-way sets");
        }
        this.name = name;
        this.numLines = numLines;
        this.ways = ways;
        this.next = next;
        numSets = numLines / ways;
        lines = new CacheLine[numLines]; // one slot per line; set s uses indexes s*ways to s*ways + ways - 1
        nextVictim = new int[numSets];   // one round-robin counter per set, all start at 0

        for (int i = 0; i < numLines; i++) {
            lines[i] = new CacheLine();
        }
        accessCost = Math.max(1, (int) Math.ceil(numLines * MemoryConfig.LINE_SIZE / (double) MemoryConfig.INTS_PER_CACHE_CYCLE));
    }

    // Hardware calls this on L1: one int at any physical address.
    // if the cache holds the address, satisfy the load; if not, fill from the next level, then complete it.
    public int load(int address) {
        cycles += accessCost;
        int offset = address % MemoryConfig.LINE_SIZE; // position inside the line
        int base = address - offset; // rounded down to the line boundary
        CacheLine line = getLine(base); // hit, or fill on miss
        return line.data[offset];
    }

    // Hardware calls this on L1: write one int at any physical address.
    // Same lookup as load (fill on miss), then change the one int and mark the line dirty,
    // so it gets written down when it is evicted.
    public void store(int address, int value) {
        cycles += accessCost;
        int offset = address % MemoryConfig.LINE_SIZE;
        int base = address - offset;
        CacheLine line = getLine(base);
        line.data[offset] = value;
        line.dirty = true;
    }

    // the cache above calls this on a miss.
    // Returns a COPY of one line, so the caller can't change our data by accident.
    @Override
    public int[] loadLine(int baseAddress) {
        cycles += accessCost;
        CacheLine line = getLine(baseAddress);
        int[] copy = new int[MemoryConfig.LINE_SIZE];
        System.arraycopy(line.data, 0, copy, 0, MemoryConfig.LINE_SIZE);
        return copy;
    }

    // l2 calls storeLine on l3
    // Copies the ints in and marks the line dirty, since the level below us is now out of date.
    @Override
    public void storeLine(int baseAddress, int[] value) {
        cycles += accessCost;
        CacheLine line = getLine(baseAddress);
        System.arraycopy(value, 0, line.data, 0, MemoryConfig.LINE_SIZE);
        line.dirty = true;
    }

    // Remap step 1 (spec: "write out any dirty cache lines"): send every dirty line to the next level and mark it
    // clean. Only pushes ONE level down, so the caller flushes top-down: L1, then L2, then L3 (L1's dirty lines land
    // in L2 and must still travel on to L3 and memory).
    public void flush() {
        for (CacheLine line : lines) {
            // FIX: was !valid && !dirty (wrote back exactly the lines that are empty or clean). Only real, changed
            // lines need saving
            if (line.valid && line.dirty) {
                next.storeLine(line.baseAddress, line.data);
                line.dirty = false;
            }
        }
    }

    // Remap step 2 (spec: "clear all of the caches"): forget every line and reset the round-robin counters.
    // Flushes first so dirty data is never lost, even if a caller forgets to flush.
    public void clear() {
        this.flush();
        for (CacheLine line : lines) {
            line.valid = false;
            line.dirty = false;
        }
        Arrays.fill(nextVictim, 0); // FIX: moved out of the loop; it only needs to run once
    }

    // Which set this base address belongs to: its line number, wrapped around the number of sets.
    // Fully associative has 1 set (always 0); direct mapped has one set per line.
    private int setIndex(int baseAddress) {
        int lineNumber = baseAddress / MemoryConfig.LINE_SIZE;
        return lineNumber % numSets;
    }

    // Determine if it holds the address: search only this set's `ways` lines.
    // Returns the valid line holding baseAddress, or null on a miss.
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

    // Miss handling, per the spec: choose a victim line in this set, write it to the next level if it was dirty,
    // ask the next level for the new data, then populate the chosen line (round-robin).
    private CacheLine fill(int baseAddress) {
        int set = setIndex(baseAddress);
        int victimIndex = set * ways + nextVictim[set];
        CacheLine victim = lines[victimIndex];

        nextVictim[set] = (nextVictim[set] + 1) % ways;
        if (victim.valid && victim.dirty) {
            next.storeLine(victim.baseAddress, victim.data); // must happen before baseAddress is overwritten
        }
        victim.data = next.loadLine(baseAddress);
        victim.baseAddress = baseAddress;
        victim.valid = true;
        victim.dirty = false;

        return victim;
    }

    // the line if we already hold it (hit), otherwise fill it (miss).
    private CacheLine getLine(int baseAddress) {
        CacheLine line = find(baseAddress);
        if (line == null) {
            return fill(baseAddress);
        } else {
            return line;
        }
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
}
