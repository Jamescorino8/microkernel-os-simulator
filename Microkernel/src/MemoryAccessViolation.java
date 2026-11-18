public class MemoryAccessViolation extends Exception {
    public MemoryAccessViolation(int vAddress) {
        super("no mapping for virtual address " + vAddress);
    }
}
