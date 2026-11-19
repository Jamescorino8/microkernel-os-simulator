// Allocates memory, uses its edges correctly, then reads one past the end.
public class SegfaultTest extends UserProcess {
    public SegfaultTest() {
        super("SegfaultTest");
    }

    @Override
    public void run() {
        int base = allocate(2);
        int lastValid = base + 2 * MemoryConfig.PAGE_SIZE - 1;

        store(base, 5);
        store(lastValid, 6);
        System.out.println(getName() + " edges of own memory " + (load(base) == 5 && load(lastValid) == 6 ? "PASS" : "FAIL"));

        System.out.println(getName() + " reading past its memory...");
        load(lastValid + 1); // segfault: killSelf never returns
        System.out.println(getName() + " SHOULD NOT PRINT THIS");
        // the Kernel's exit handling must release both pages
    }
}
