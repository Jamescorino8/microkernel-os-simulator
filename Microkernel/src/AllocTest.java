public class AllocTest extends UserProcess {
    public AllocTest() {
        super("AllocTest");
    }

    @Override
    public void run() {
        int first = allocate(3);  // expect v0
        cooperate();
        int second = allocate(2); // expect v768
        cooperate();

        free(first);
        cooperate();
        allocate(1000); // more pages than exist: expect allocateFailed
        cooperate();
        free(12345); // not an allocation: expect a Kernel warning
        cooperate();
        free(second); // free count should be back to 64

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

    // No reply on free, so never wait for one
    private void free(int vAddress) {
        sendMessage(new Message(0, Kernel.KernelMessageType.free.ordinal(), vAddress));
    }
}
