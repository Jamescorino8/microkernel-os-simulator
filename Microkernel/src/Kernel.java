public class Kernel extends Process {
    public enum KernelMessageType {
        createProcess, locate, reschedule, exit
    }

    private MessageExchange messageExchange;
    private int lastScheduled = 0; // array index of the last process started; round robin resumes after it

    public Kernel(Process[] startupProcesses) {
        super("kernel");
        this.messageExchange = new MessageExchange(); // starts MessageExchange's thread

        messageExchange.registerProcess(new PCB(this)); // first PCB created , PID 0

        for (Process p : startupProcesses) {
            messageExchange.registerProcess(new PCB(p)); // PIDs assigned in array order
        }

        scheduleNext(); // nothing is running yet, so start the first process
    }

    @Override
    public void run() {
        while (true) {
            Message m = getMessage(); // blocks until a message arrives

            if (m.getWhat() == KernelMessageType.createProcess.ordinal()) {
                handleCreateProcess(m);
            } else if (m.getWhat() == KernelMessageType.locate.ordinal()) {
                handleLocate(m);
            } else if (m.getWhat() == KernelMessageType.reschedule.ordinal()) {
                handleReschedule(m);
            } else if (m.getWhat() == KernelMessageType.exit.ordinal()) {
                handleExit(m);
            }
        }
    }

    private void handleReschedule(Message m) {
        PCB sender = messageExchange.findPcbByPid(m.getSenderPid());
        if (sender != null) {
            PCB.ProcessState reason = (PCB.ProcessState) m.getData()[0];
            Process p = sender.getProcess();

            sender.setState(reason);
            // The state is set first, then re-checked: if MessageExchange already delivered the message
            // (or freed the slot) before the state was set, it had nothing to flip, so fix it here.
            // A quantum that expired just means "go to the back of the line", so it stays runnable.
            if (reason == PCB.ProcessState.quantumExpired
                    || (reason == PCB.ProcessState.inboxEmpty && !p.inbox.isEmpty())
                    || (reason == PCB.ProcessState.outboxFull && !p.outbox.isFull())) {
                sender.setState(PCB.ProcessState.runnable);
            }
        }
        scheduleNext();
    }

    private void handleExit(Message m) {
        messageExchange.removePcb(m.getSenderPid());
        scheduleNext();
    }

    // round robin: resume the scan after the last process started, wrapping around, skipping the Kernel
    private void scheduleNext() {
        PCB[] pcbs = messageExchange.getPcbs();
        for (int i = 1; i <= pcbs.length; i++) {
            int index = (lastScheduled + i) % pcbs.length;
            PCB pcb = pcbs[index];
            if (pcb == null || pcb.getPid() == 0) continue; // empty slot, or the Kernel itself
            if (pcb.getState() == PCB.ProcessState.runnable && pcb.getProcess() instanceof UserProcess) {
                lastScheduled = index;
                pcb.getProcess().stop.release(); // let it run
                return;
            }
        }
        // nothing runnable right now; Idle (always runnable) normally prevents this
    }

    private void handleCreateProcess(Message m) {
        Process newProcess = (Process) m.getData()[0]; // cast as Process
        messageExchange.registerProcess(new PCB(newProcess));
    }

    private void handleLocate(Message m) {
        String targetName = (String) m.getData()[0];
        PCB found = messageExchange.findPcbByName(targetName);

        if (found != null) {
            // reply to whoever sent request
            Message reply = new Message(m.getSenderPid(), KernelMessageType.locate.ordinal(), found.getPid());
            sendMessage(reply);
        }
        // if found == null, no reply sent
    }
}
