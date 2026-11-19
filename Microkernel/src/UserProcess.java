import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public abstract class UserProcess extends Process {
    private static final long QUANTUM_MS = 100;

    // one shared timer for every user process; daemon so it never keeps the program alive
    private static final ScheduledExecutorService TIMER = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r);
        t.setDaemon(true);
        return t;
    });

    /**
     * A reschedule message for the Kernel, kept here instead of in the outbox because the outbox may be full.
     * MessageExchange delivers it to the Kernel and then clears it.
     */
    protected volatile Message forKernel;
    private volatile boolean timeUp = false;
    private volatile int quantumId = 0;

    public UserProcess(String name) {
        super(name);
    }

    @Override
    protected void beforeRun() {
        sleepUntilScheduled(); // wait for the Kernel's first release()
    }

    // Subclasses call this in their work loops; it only does something once the quantum has expired
    public void cooperate() {
        if (timeUp) { // check timer
            setForKernel(new Message(0, Kernel.KernelMessageType.reschedule.ordinal(), PCB.ProcessState.quantumExpired));
            sleepUntilScheduled();
        }
    }

    @Override
    protected void sendMessage(Message m) {
        while (!outbox.writeMessage(m)) {
            setForKernel(new Message(0, Kernel.KernelMessageType.reschedule.ordinal(), PCB.ProcessState.outboxFull));
            sleepUntilScheduled();
        }
    }

    @Override
    protected Message getMessage() {
        // always succeeds
        Optional<Message> m = inbox.getMessage();
        while (m.isEmpty()) {
            setForKernel(new Message(0, Kernel.KernelMessageType.reschedule.ordinal(), PCB.ProcessState.inboxEmpty));
            sleepUntilScheduled();
            m = inbox.getMessage();
        }
        return m.get();
    }

    // Blocks until the Kernel release()s stop, then begins a fresh quantum
    private void sleepUntilScheduled() {
        try {
            stop.acquire();
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        timeUp = false;
        startTimer();
    }

    // each quantum schedules one task; it only counts if no newer quantum has started
    private void startTimer() {
        int myId = ++quantumId;
        TIMER.schedule(() -> {
            if (quantumId == myId) {
                timeUp = true;
            }
        }, QUANTUM_MS, TimeUnit.MILLISECONDS);
    }

    public void setForKernel(Message msg) {
        this.forKernel = msg;
    }

    // Returns the virtual address, or -1 if the Kernel said no
    protected int allocate(int pages) {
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
    protected void free(int vAddress) {
        sendMessage(new Message(0, Kernel.KernelMessageType.free.ordinal(), vAddress));
        Message reply = getMessage();
        if (reply.getWhat() == Kernel.KernelMessageType.free.ordinal()) {
            System.out.println(getName() + " freed v" + vAddress);
        } else {
            System.out.println(getName() + " free v" + vAddress + " failed: " + reply.getData()[0]);
        }
    }

    // Segfault: this process is killed and never returns.
    protected int load(int vAddress) {
        try {
            return Hardware.getInstance().load(vAddress);
        } catch (MemoryAccessViolation e) {
            killSelf(e);
        }
        return 0;
    }

    protected void store(int vAddress, int value) {
        try {
            Hardware.getInstance().store(vAddress, value);
        } catch (MemoryAccessViolation e) {
            killSelf(e);
        }
    }

    // Print the segfault, tell the Kernel to exit (it frees our pages), then block forever
    private void killSelf(MemoryAccessViolation e) {
        System.out.println(getName() + " segfault: " + e.getMessage() + ", killed");
        sendMessage(new Message(0, Kernel.KernelMessageType.exit.ordinal()));
        while (true) {
            try {
                stop.acquire();
            } catch (InterruptedException ignored) {
                // stay dead
            }
        }
    }
}
