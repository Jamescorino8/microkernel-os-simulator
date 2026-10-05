import java.util.Optional;

public abstract class UserProcess extends Process {
    private static final long QUANTUM_MS = 50;

    /**
     * if the outbox is full, and we need to communicate with the kernel to tell it to put our
     * process to sleep, This is used only for a new message, reschedule.Deliver this message in
     * MessageExchange (when it exists).
     */
    protected volatile Message forKernel;
    private volatile boolean timeUp = false; // written by the timer thread, read by this process's thread
    private volatile int quantumId = 0; // lets a stale timer from an earlier quantum be ignored

    public UserProcess(String name) {
        super(name);
    }

    @Override
    protected void beforeRun() {
        sleepUntilScheduled(); // wait for the Kernel's first release()
    }

    // Checks if time is up, then reschedules and waits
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
        int myId = ++quantumId; // only this process's thread writes quantumId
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
