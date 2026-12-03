// One slot in a cache: a copy of one memory line plus bookkeeping.
public class CacheLine {
    int baseAddress; // which memory line is stored here
    int[] data; // the LINE_SIZE ints
    boolean valid; // false unless line is filled for the first time
    boolean dirty; // true once something writes into this line
    long lastUsed;

    public CacheLine() {
        data = new int[MemoryConfig.LINE_SIZE];
        valid = false;
        dirty = false;
    }
}
