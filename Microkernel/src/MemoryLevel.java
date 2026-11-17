// Anything that can sit below a cache: another Cache, or MainMemory.
// Traffic between levels is always whole lines at line-aligned base addresses.
public interface MemoryLevel {
    int[] loadLine(int baseAddress);

    void storeLine(int baseAddress, int[] value);
}
