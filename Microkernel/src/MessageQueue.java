import java.util.Optional;

public class MessageQueue {
    private Message[] messages; // ring buffer array
    private int head;   // next slot to write to
    private int tail;   // next slot to read from
    private int count;  // how many messages currently stored

    public MessageQueue() {
        messages = new Message[12];
        head = 0;
        tail = 0;
        count = 0;
    }

    protected boolean isEmpty() { return count == 0; }

    protected boolean isFull() { return count == messages.length; }

    protected boolean writeMessage(Message m) {
        if (count == messages.length) { return false; } // blocks and retries when full
        messages[head] = m;
        head = (head + 1) % messages.length; // reset/wrap head to 0 using modulo
        count++;
        return true;
    }

    protected Optional<Message> getMessage() {
        if (count == 0) { return Optional.empty(); } // blocks and retries when empty
        Message m = messages[tail];
        tail = (tail + 1) % messages.length; // reset/wrap tail to 0 using modulo
        count--;
        return Optional.of(m);
    }
}