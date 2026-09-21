import java.util.Optional;
import java.util.concurrent.Semaphore;

public abstract class Process implements Runnable {
    private String name;
    private Thread thread;

    // Protected so MessageExchange can access directly
    protected MessageQueue inbox,  outbox;
    protected Semaphore inboxEmpty,  outboxFull;

    public Process(String name) {
        this.name = name;
        this.inbox = new MessageQueue();
        this.outbox = new MessageQueue();
        this.inboxEmpty = new Semaphore(0);
        this.outboxFull = new Semaphore(0);
        this.thread = new Thread(this);
        this.thread.start(); // last line
    }

    protected void sendMessage(Message m) {
        // always succeeds
        while (!outbox.writeMessage(m)) {
            try {
                outboxFull.acquire(); // block until outbox has room
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    protected Message getMessage() {
        // always succeeds
        Optional<Message> m = inbox.getMessage();
        while (m.isEmpty()) {
           try {
               inboxEmpty.acquire(); // blocks until inbox has message
           } catch (InterruptedException e) {
               e.printStackTrace();
           }
           m = inbox.getMessage();
        }
        return m.get();
    }

    protected String getName() { return name; }

    @Override
    public String toString() {
        return name;
    }
}