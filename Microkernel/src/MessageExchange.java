import java.util.LinkedList;
import java.util.Objects;
import java.util.Optional;

public class MessageExchange extends Process {
    private PCB[] pcbs; // registry of every known process

    public MessageExchange() {
        super("MessageExchange");
        this.pcbs = new PCB[100];
    }

    @Override
    public void run() {
        try  {
            Thread.sleep(1000); // give Kernel time to register all PCBs before scanning
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        while (true) {
            for (PCB pcb : pcbs) {
                if (pcb == null) continue; // unfilled slot
                deliverFromOutbox(pcb);
                flushBacklog(pcb);
            }
            try {
                Thread.sleep(10); // pause so other threads get CPU time between passes
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
    }

    protected void registerProcess(PCB pcb) {
        for (int i = 0; i < pcbs.length; i++) {
            if (pcbs[i] == null) {
                pcbs[i] = pcb;
                return;
            }
        }
        System.out.println("PCB array full, could not register: " + pcb.getProcess()); // no room left
    }

    private void deliverFromOutbox(PCB pcb) {
        Optional<Message> maybeMessage = pcb.getProcess().outbox.getMessage();
        if (maybeMessage.isEmpty()) return;

        Message message = maybeMessage.get();
        message.setSenderPid(pcb.getPid());

        PCB targetPcb = findPcbByPid(message.getTargetPid());
        if (targetPcb == null) {
            System.out.println("No process found for target PID: " + message.getTargetPid());
            return;
        }

        if (targetPcb.getProcess().inbox.writeMessage(message)) {
            // when sender's outbox gains free slot, wake them
            if (pcb.getProcess().outboxFull.hasQueuedThreads()) {
                pcb.getProcess().outboxFull.release();
            }
            // when target's inbox gains a message, wake them
            if (targetPcb.getProcess().inboxEmpty.hasQueuedThreads()) {
                targetPcb.getProcess().inboxEmpty.release();
            }
        } else {
            // hold message when target's inbox is full
            targetPcb.getBacklog().add(message);
        }
    }

    private PCB findPcbByPid(int pid) {
        for (PCB pcb : pcbs) {
            if (pcb != null && pcb.getPid() == pid) {
                return pcb;
            }
        }
        return null;
    }

    protected PCB findPcbByName(String name) {
        for (PCB pcb : pcbs) {
            if (pcb != null && Objects.equals(pcb.getProcess().getName(), name)) {
                return pcb;
            }
        }
        return null;
    }

    private void flushBacklog(PCB pcb) {
        LinkedList<Message> backlog = pcb.getBacklog();
        while (!backlog.isEmpty()) {
            Message message = backlog.peekFirst();
            if (pcb.getProcess().inbox.writeMessage(message)) {
                backlog.removeFirst();
                if (pcb.getProcess().inboxEmpty.hasQueuedThreads()) {
                    pcb.getProcess().inboxEmpty.release();
                }
            } else {
                break; // stop when inbox is full
            }
        }
    }
}