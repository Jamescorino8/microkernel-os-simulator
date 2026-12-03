public class TransistorCost {
    private TransistorCost() {
    }

    public static int log2(int powerOfTwo) {
        if (powerOfTwo <= 0 || Integer.bitCount(powerOfTwo) != 1) {
            throw new IllegalArgumentException(powerOfTwo + " is not a power of two");
        }
        return Integer.numberOfTrailingZeros(powerOfTwo);
    }

    public static long cacheCost(int numLines, int ways, int lineSize) {
        int tagBits = MemoryConfig.ADDRESS_BITS - log2(lineSize);
        long bitsPerLine = (long) lineSize * MemoryConfig.INT_BITS + tagBits + 1 + 1;
        long storedTransistors = numLines * bitsPerLine * MemoryConfig.TRANSISTORS_PER_STORED_BIT;
        long compareTransistors = (long) ways * tagBits * MemoryConfig.TRANSISTORS_PER_COMPARED_BIT;
        return storedTransistors + compareTransistors;
    }

    public static long tlbCost(int entries, int pageSize) {
        int pageNumberBits = MemoryConfig.ADDRESS_BITS - log2(pageSize);
        long bitsPerEntry = pageNumberBits * 2L + 1;
        long storedTransistors = entries * bitsPerEntry * MemoryConfig.TRANSISTORS_PER_STORED_BIT;
        long compareTransistors = (long) entries * pageNumberBits * MemoryConfig.TRANSISTORS_PER_COMPARED_BIT;
        return storedTransistors + compareTransistors;
    }
}
