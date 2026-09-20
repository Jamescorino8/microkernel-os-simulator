import java.util.Optional;
import java.util.concurrent.Semaphore;

public abstract class Process implements Runnable {
    private String name;
    private Thread thread;
    protected MessageQueue inbox,  outbox;
    protected Semaphore inboxEmpty,  outboxFull;

    public Process(String name) {
        this.name = name;
        this.inbox = new MessageQueue();
        this.outbox = new MessageQueue();
        this.inboxEmpty = new Semaphore(0);
        this.outboxFull = new Semaphore(0);
        this.thread = new Thread(this);
        this.thread.start();
    }

    protected void sendMessage(Message m) {
        while (!outbox.writeMessage(m)) {
            try {
                outboxFull.acquire();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    protected Message getMessage() {
        Optional<Message> m = inbox.getMessage();
        while (m.isEmpty()) {
           try {
               inboxEmpty.acquire();
           } catch (InterruptedException e) {
               e.printStackTrace();
           }
           m = inbox.getMessage();
        }
        return m.get();
    }

    protected Object getName() { return name; }

    @Override
    public String toString() {
        return name;
    }
}