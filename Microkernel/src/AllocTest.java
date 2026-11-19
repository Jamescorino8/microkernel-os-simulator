// Exercises allocate/free/exit through Kernel messages, and checks remap by touching memory through Hardware.
public class AllocTest extends UserProcess {
    public AllocTest() {
        super("AllocTest");
    }

    @Override
    public void run() {
        Hardware hw = Hardware.getInstance();
        try {
            // remap on allocate
            int first = allocate(3);  // expect v0
            hw.store(first, 42);
            report("store right after allocate", hw.load(first) == 42);

            // allocate blocks for its reply
            int second = allocate(2); // expect v768
            report("data survives context switch", hw.load(first) == 42);

            hw.store(second + 5, 7);
            report("second allocation mapped", hw.load(second + 5) == 7);

            // free remaps
            free(first);
            boolean caught = false;
            try {
                hw.load(first);
            } catch (MemoryAccessViolation e) {
                caught = true;
            }
            report("use after free caught", caught);

            allocate(1000); // more pages than exist: expect allocateFailed
            free(12345);    // not an allocation: expect freeFailed
        } catch (MemoryAccessViolation e) {
            System.out.println(getName() + " unexpected: " + e.getMessage());
        }
        sendMessage(new Message(0, Kernel.KernelMessageType.exit.ordinal()));
    }

    // Returns the virtual address, or -1 if the Kernel said no
    private int allocate(int pages) {
        sendMessage(new Message(0, Kernel.KernelMessageType.allocate.ordinal(), pages));
        Message reply = getMessage();
        if (reply.getWhat() == Kernel.KernelMessageType.allocate.ordinal()) {
            int vAddress = (int) reply.getData()[0];
            System.out.println(getName() + " allocated " + pages + " pages at v" + vAddress);
            return vAddress;
        }
        System.out.println(getName() + " allocate " + pages + " failed: " + reply.getData()[0]);
        return -1;
    }

    // Waits for the reply
    private void free(int vAddress) {
        sendMessage(new Message(0, Kernel.KernelMessageType.free.ordinal(), vAddress));
        Message reply = getMessage();
        if (reply.getWhat() == Kernel.KernelMessageType.free.ordinal()) {
            System.out.println(getName() + " freed v" + vAddress);
        } else {
            System.out.println(getName() + " free v" + vAddress + " failed: " + reply.getData()[0]);
        }
    }

    private void report(String name, boolean passed) {
        System.out.println(getName() + " " + name + (passed ? " PASS" : " FAIL"));
    }
}
