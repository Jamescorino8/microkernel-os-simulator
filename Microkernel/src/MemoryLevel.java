// Anything below a cache (Cache or MainMemory); traffic is always whole, line-aligned lines
public interface MemoryLevel {
    int[] loadLine(int baseAddress);

    void storeLine(int baseAddress, int[] value);
}
