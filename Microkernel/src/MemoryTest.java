import java.util.Arrays;

// Standalone test for MainMemory
public class MemoryTest {
    public static void main(String[] args) {
        MainMemory mem = new MainMemory();
        int[] pattern = {1, 2, 3, 4, 5, 6, 7, 8};
        int lastBase = MemoryConfig.MEMORY_SIZE - MemoryConfig.LINE_SIZE;

        check("memory size", MemoryConfig.MEMORY_SIZE == 16384);
        // test 1: storeLine then loadLine at the same base gives back the same values
        mem.storeLine(16, pattern);
        int[] loaded = mem.loadLine(16); // returns copy of line in memory
        check("store then load", Arrays.equals(loaded, pattern));

        // test 2: changing the array loadLine returned does NOT change memory (proves it's a copy)
        loaded[0] = 999; // changes local copy of line from memory
        int[] again = mem.loadLine(16);
        check("load returns a copy", again[0] == 1);

        // test 3: storeLine keeps a copy
        pattern[1] = 777; // change caller's array AFTER it was stored
        int[] afterEdit = mem.loadLine(16);
        check("store keeps a copy", afterEdit[1] == 2);


        // test 4: unaligned base (13) throws
        boolean threwUnaligned = false;
        try {
            mem.loadLine(13);
        } catch (IllegalArgumentException e) {
            threwUnaligned = true;
        }
        check("unaligned throws", threwUnaligned);


        // test 5: base past the end (MEMORY_SIZE) throws
        boolean threwPastEnd = false;
        try {
            mem.loadLine(MemoryConfig.MEMORY_SIZE);
        } catch (IllegalArgumentException e) {
            threwPastEnd = true;
        }
        check("past end throws", threwPastEnd);

        // test 6: last valid line (MEMORY_SIZE - LINE_SIZE) works
        mem.storeLine(lastBase, pattern);
        boolean lastLineValid = Arrays.equals(mem.loadLine(lastBase), pattern);
        check("last line valid", lastLineValid);

    }

    private static void check(String name, boolean passed) {
        if (passed) System.out.println(name + " PASS");
        else System.out.println(name + " FAIL");
    }
}
