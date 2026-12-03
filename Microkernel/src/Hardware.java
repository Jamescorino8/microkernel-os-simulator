import java.util.Arrays;

// Simulated MMU + L1/L2/L3/memory; shared by all processes and the Kernel, and only calls L1
public class Hardware {
    private static final Hardware INSTANCE = new Hardware();
    private final MainMemory memory;
    private final Cache l3;
    private final Cache l2;
    private final Cache l1;
    private Mapping[] mappings = new Mapping[0]; // the running process's full table
    private final Mapping[] tlb = new Mapping[MemoryConfig.TLB_SIZE]; // null slot = empty

    private int nextTlbVictim;
    private int tlbMisses;
    private long tlbCycles;

    private Hardware() {
        memory = new MainMemory();
        l3 = new Cache("L3", MemoryConfig.L3_LINES, MemoryConfig.L3_WAYS, memory);
        l2 = new Cache("L2", MemoryConfig.L2_LINES, MemoryConfig.L2_WAYS, l3);
        l1 = new Cache("L1", MemoryConfig.L1_LINES, MemoryConfig.L1_WAYS, l2);
    }

    public static Hardware getInstance() {
        return INSTANCE;
    }

    // synchronized: user threads (load/store) and the Kernel thread (remap) both call in
    // read one int at a virtual address
    public synchronized int load(int vAddress) throws MemoryAccessViolation {
        int physical = translate(vAddress);
        return l1.load(physical);
    }

    // write one int at a virtual address
    public synchronized void store(int vAddress, int value) throws MemoryAccessViolation {
        int physical = translate(vAddress);
        l1.store(physical, value);
    }

    // Kernel, on context switch: empty the caches and TLB and install the new table
    public synchronized void remap(Mapping[] newOne) {
        l1.clear();
        l2.clear();
        l3.clear();
        Arrays.fill(tlb, null);
        nextTlbVictim = 0;
        mappings = newOne.clone();
    }

    public synchronized int getTlbMisses() {
        return tlbMisses;
    }

    // translate Virtual to physical
    private int translate(int vAddress) throws MemoryAccessViolation {
        if (vAddress < 0) {
            throw new MemoryAccessViolation(vAddress);
        }
        int offset = vAddress % MemoryConfig.PAGE_SIZE;
        int virtualPage = vAddress - offset;

        Mapping entry = tlbLookup(virtualPage);
        if (entry == null) {
            entry = findMapping(virtualPage);
            tlbCycles += MemoryConfig.TLB_MISS_CYCLES;
            if (entry == null) {
                throw new MemoryAccessViolation(vAddress);
            }
            tlbMisses++;
            tlbInsert(entry);
        }
        return entry.physicalAddress() + offset;
    }

    private Mapping tlbLookup(int virtualPage) {
        for (Mapping m : tlb) {
            if (m != null && m.virtualAddress() == virtualPage) {
                return m;
            }
        }
        return null;
    }

    private Mapping findMapping(int virtualPage) {
        for (Mapping m : mappings) {
            if (m.virtualAddress() == virtualPage) {
                return m;
            }
        }
        return null;
    }

    private void tlbInsert(Mapping m) {
        tlb[nextTlbVictim] = m;
        nextTlbVictim = (nextTlbVictim + 1) % tlb.length;
    }

    // Cycle totals in a fixed order: L1, L2, L3, memory, TLB. Tests and Part 5 reports read these.
    public synchronized long[] cycleCounts() {
        return new long[]{l1.getCycles(), l2.getCycles(), l3.getCycles(), memory.getCycles(), tlbCycles};
    }

    // One line per component, then the total
    public synchronized String timingReport() {
        long[] c = cycleCounts();
        long total = c[0] + c[1] + c[2] + c[3] + c[4];
        return "L1 (cost " + l1.getAccessCost() + "): " + c[0] + " cycles\n"
                + "L2 (cost " + l2.getAccessCost() + "): " + c[1] + " cycles\n"
                + "L3 (cost " + l3.getAccessCost() + "): " + c[2] + " cycles\n"
                + "Memory (cost " + MemoryConfig.MEMORY_CYCLES + "): " + c[3] + " cycles\n"
                + "TLB misses (cost " + MemoryConfig.TLB_MISS_CYCLES + "): " + c[4] + " cycles\n"
                + "TOTAL: " + total + " cycles";
    }

    // {L1, L2, L3, TLB}
    public synchronized long[] transistorCounts() {
        return new long[]{l1.transistorCount(), l2.transistorCount(), l3.transistorCount(),
                TransistorCost.tlbCost(tlb.length, MemoryConfig.PAGE_SIZE)};
    }

    public synchronized String transistorReport() {
        long[] t = transistorCounts();
        long total = t[0] + t[1] + t[2] + t[3];
        return "L1: " + t[0] + " transistors\n"
                + "L2: " + t[1] + " transistors\n"
                + "L3: " + t[2] + " transistors\n"
                + "TLB: " + t[3] + " transistors\n"
                + "TOTAL: " + total + " transistors";
    }

    // Zero every counter so a test measures only itself
    public synchronized void resetTiming() {
        l1.resetCycles();
        l2.resetCycles();
        l3.resetCycles();
        memory.resetCycles();
        tlbCycles = 0;
    }
}
