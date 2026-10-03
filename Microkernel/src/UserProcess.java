import java.util.Optional;
import java.util.concurrent.Semaphore;

public class UserProcess extends Process {

    private Semaphore stop;

    /**
     * if the outbox is full, and we need to communicate with the kernel to tell it to put our
     * process to sleep, This is used only for a new message, reschedule.Deliver this message in
     * MessageExchange (when it exists).
     */
    protected Message forKernel;

    private Boolean timeUp;

    public UserProcess(String name) {
        super(name);
        stop = new Semaphore(0);
        timeUp = false;
    }

    @Override
    public void run() {
        cooperate();
    }

    // Checks if time is up, then reschedules and waits
    public void cooperate() {
        if (timeUp) { // check timer
            setForKernel(new Message(0, Kernel.KernelMessageType.reschedule.ordinal(), PCB.ProcessState.quantumExpired));
            try {
                stop.acquire();
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            timeUp = false;
        }
    }

    @Override
    protected void sendMessage(Message m) {
        // always succeeds
        while (!outbox.writeMessage(m)) {
            setForKernel(new Message(0, Kernel.KernelMessageType.reschedule.ordinal(), PCB.ProcessState.outboxFull));
            try {
                stop.acquire();
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
        }
    }

    @Override
    protected Message getMessage() {
        // always succeeds
        Optional<Message> m = inbox.getMessage();
        while (m.isEmpty()) {
            setForKernel(new Message(0, Kernel.KernelMessageType.reschedule.ordinal(), PCB.ProcessState.inboxEmpty));
            try {
                stop.acquire();
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            m = inbox.getMessage();
        }
        return m.get();
    }

    public Boolean getTimeUp() {
        return timeUp;
    }

    public void setForKernel(Message msg) {
        this.forKernel = msg;
    }
}
