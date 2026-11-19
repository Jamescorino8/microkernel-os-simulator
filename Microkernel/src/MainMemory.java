// Simulated RAM. Not a process: only L3 calls it, through whole-line transfers.
public class MainMemory implements MemoryLevel {
    private final int[] memory = new int[MemoryConfig.MEMORY_SIZE];

    private long cycles;

    // Returns a COPY of the line FROM memory starting at baseAddress.
    public int[] loadLine(int baseAddress) {
        cycles += MemoryConfig.MEMORY_CYCLES;
        checkBase(baseAddress);
        int[] line = new int[MemoryConfig.LINE_SIZE];
        System.arraycopy(memory, baseAddress, line, 0, MemoryConfig.LINE_SIZE);
        return line;
    }

    // Copies value FROM value INTO memory starting at baseAddress.
    public void storeLine(int baseAddress, int[] value) {
        cycles += MemoryConfig.MEMORY_CYCLES;
        checkBase(baseAddress);
        System.arraycopy(value, 0, memory, baseAddress, MemoryConfig.LINE_SIZE);
    }

    // check if base is a multiple of LINE_SIZE and the whole line fits in memory
    private void checkBase(int baseAddress) {
        boolean aligned = baseAddress % MemoryConfig.LINE_SIZE == 0;
        boolean inRange = baseAddress >= 0 && baseAddress + MemoryConfig.LINE_SIZE - 1 < MemoryConfig.MEMORY_SIZE;
        if (!(aligned && inRange)) {
            throw new IllegalArgumentException("bad base address: " + baseAddress);
        }
    }

    public long getCycles() {
        return cycles;
    }

    public void resetCycles() {
        cycles = 0;
    }
}
