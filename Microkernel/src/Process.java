import java.util.Optional;
import java.util.concurrent.Semaphore;

public abstract class Process implements Runnable {
    private String name;
    private Thread thread;

    // Protected so MessageExchange can access directly
    protected MessageQueue inbox, outbox;
    protected final Semaphore stop = new Semaphore(0);

    public Process(String name) {
        this.name = name;
        this.inbox = new MessageQueue();
        this.outbox = new MessageQueue();
        this.thread = new Thread(() -> {
            beforeRun();
            run();
        });
        this.thread.start(); // last line
    }

    protected void beforeRun() {
    }

    // never gets reschedule so just waits until room
    protected void sendMessage(Message m) {
        while (!outbox.writeMessage(m)) {
            try {
                Thread.sleep(1);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    protected Message getMessage() {
        Optional<Message> m = inbox.getMessage();
        while (m.isEmpty()) {
            try {
                Thread.sleep(1); // don't burn a whole CPU core spinning
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            m = inbox.getMessage();
        }
        return m.get();
    }

    protected String getName() {
        return name;
    }

    @Override
    public String toString() {
        return name;
    }
}
