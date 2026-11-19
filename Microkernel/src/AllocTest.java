// Exercises allocate/free/exit through Kernel messages, and checks remap by touching memory.
public class AllocTest extends UserProcess {
    public AllocTest() {
        super("AllocTest");
    }

    @Override
    public void run() {
        // remap on allocate
        int first = allocate(3);  // expect v0
        store(first, 42);
        report("store right after allocate", load(first) == 42);

        // allocate blocks for its reply
        int second = allocate(2); // expect v768
        report("data survives context switch", load(first) == 42);

        store(second + 5, 7);
        report("second allocation mapped", load(second + 5) == 7);

        // free remaps.
        free(first);
        boolean caught = false;
        try {
            Hardware.getInstance().load(first);
        } catch (MemoryAccessViolation e) {
            caught = true;
        }
        report("use after free caught", caught);

        allocate(1000); // more pages than exist: expect allocateFailed
        free(12345);    // not an allocation: expect freeFailed

        // exit must release second
        sendMessage(new Message(0, Kernel.KernelMessageType.exit.ordinal()));
    }

    private void report(String name, boolean passed) {
        System.out.println(getName() + " " + name + (passed ? " PASS" : " FAIL"));
    }
}
