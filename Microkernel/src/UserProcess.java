import java.util.Optional;

public abstract class UserProcess extends Process {
    private static final long QUANTUM_MS = 50;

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

    // each quantum gets its own timer thread; it only counts if no newer quantum has started
    private void startTimer() {
        int myId = ++quantumId;
        Thread timer = new Thread(() -> {
            try {
                Thread.sleep(QUANTUM_MS);
            } catch (InterruptedException e) {
                return;
            }
            if (quantumId == myId) {
                timeUp = true;
            }
        });
        timer.setDaemon(true);
        timer.start();
    }

    public void setForKernel(Message msg) {
        this.forKernel = msg;
    }
}
