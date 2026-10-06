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
        try {
            Thread.sleep(1000); // give Kernel time to register all PCBs before scanning
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        while (true) {
            for (PCB pcb : pcbs) {
                if (pcb == null) continue; // unfilled slot
                deliverFromOutbox(pcb);
                deliverForKernel(pcb);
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

        if (pcb.getState() == PCB.ProcessState.outboxFull) {
            pcb.setState(PCB.ProcessState.runnable);
        }

        PCB targetPcb = findPcbByPid(message.getTargetPid());
        if (targetPcb == null) {
            System.out.println("No process found for target PID: " + message.getTargetPid());
            return;
        }

        if (targetPcb.getProcess().inbox.writeMessage(message)) {
            // check if a message landed in an inbox
            if (targetPcb.getState() == PCB.ProcessState.inboxEmpty) {
                targetPcb.setState(PCB.ProcessState.runnable);
            }
        } else {
            // hold message when target's inbox is full
            targetPcb.getBacklog().add(message);
        }
    }

    // Moves a user process's pending reschedule note into the Kernel's inbox. The note is cleared only
    // after the write succeeds, so a full Kernel inbox just means a retry on the next pass.
    private void deliverForKernel(PCB pcb) {
        if (pcb.getProcess() instanceof UserProcess up) {
            if (up.forKernel == null) {
                return;
            }

            up.forKernel.setSenderPid(pcb.getPid());
            PCB kernel = findPcbByPid(up.forKernel.getTargetPid());
            if (kernel == null) {
                System.out.println("No process found for target PID: " + up.forKernel.getTargetPid());
                return;
            }

            if (kernel.getProcess().inbox.writeMessage(up.forKernel)) {
                up.setForKernel(null);
            }
        }
    }

    protected PCB[] getPcbs() {
        return pcbs;
    }

    // clears the PCB slot for an exiting process (never the Kernel, PID 0)
    protected void removePcb(int pid) {
        if (pid == 0) return;
        for (int i = 0; i < pcbs.length; i++) {
            if (pcbs[i] != null && pcbs[i].getPid() == pid) {
                pcbs[i] = null;
                return;
            }
        }
    }

    protected PCB findPcbByPid(int pid) {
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
                // check if a message landed in an inbox
                if (pcb.getState() == PCB.ProcessState.inboxEmpty) {
                    pcb.setState(PCB.ProcessState.runnable);
                }
            } else {
                break; // stop when inbox is full
            }
        }
    }
}
