public class TransistorCost {
    private TransistorCost() {
    }

    public static int log2(int powerOfTwo) {
        if (powerOfTwo <= 0 || Integer.bitCount(powerOfTwo) != 1) {
            throw new IllegalArgumentException(powerOfTwo + " is not a power of two");
        }
        return Integer.numberOfTrailingZeros(powerOfTwo);
    }

    public static int ceilLog2(int n) {
        if (n <= 0) {
            throw new IllegalArgumentException(n + " is not positive");
        }
        return 32 - Integer.numberOfLeadingZeros(n - 1);
    }

    public static long cacheCost(int numLines, int ways, int lineSize, ReplacementPolicy policy) {
        int tagBits = MemoryConfig.ADDRESS_BITS - log2(lineSize);
        int numSets = numLines / ways;
        long bitsPerLine = (long) lineSize * MemoryConfig.INT_BITS + tagBits + 1 + 1;
        long replacementBits = switch (policy) {
            case ROUND_ROBIN -> (long) numSets * ceilLog2(ways);
            case LRU -> (long) numLines * ceilLog2(ways);
            case RANDOM -> 0;
        };
        long storedTransistors = (numLines * bitsPerLine + replacementBits) * MemoryConfig.TRANSISTORS_PER_STORED_BIT;
        long compareTransistors = (long) ways * tagBits * MemoryConfig.TRANSISTORS_PER_COMPARED_BIT;
        return storedTransistors + compareTransistors;
    }

    public static long tlbCost(int entries, int pageSize) {
        int pageNumberBits = MemoryConfig.ADDRESS_BITS - log2(pageSize);
        long bitsPerEntry = pageNumberBits * 2L + 1;
        long pointerBits = ceilLog2(entries);
        long storedTransistors = (entries * bitsPerEntry + pointerBits) * MemoryConfig.TRANSISTORS_PER_STORED_BIT;
        long compareTransistors = (long) entries * pageNumberBits * MemoryConfig.TRANSISTORS_PER_COMPARED_BIT;
        return storedTransistors + compareTransistors;
    }
}
