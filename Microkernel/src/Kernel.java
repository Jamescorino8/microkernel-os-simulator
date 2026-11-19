import java.util.ArrayList;
import java.util.Arrays;

public class Kernel extends Process {
    // true = some process owns that physical page. Kernel thread only. Safe even though Process's constructor starts
    // our thread before this initializer runs: run() blocks in getMessage(), and MessageExchange waits 1s first.
    private final boolean[] pageInUse = new boolean[MemoryConfig.NUM_PAGES];

    public enum KernelMessageType {
        createProcess, locate, reschedule, exit, allocate, free, allocateFailed, freeFailed
    }

    private MessageExchange messageExchange;
    private int lastScheduled = 0; // array index of the last process started; round-robin resumes after it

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
            } else if (m.getWhat() == KernelMessageType.allocate.ordinal()) {
                handleAllocate(m);
            } else if (m.getWhat() == KernelMessageType.free.ordinal()) {
                handleFree(m);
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

    // exit() frees all memory. Look the PCB up before removePcb deletes it.
    private void handleExit(Message m) {
        PCB pcb = messageExchange.findPcbByPid(m.getSenderPid());
        if (pcb != null) {
            int released = releaseAll(pcb);
            System.out.println("Kernel: " + pcb.getProcess().getName() + " exited, released " + released
                + " pages, free pages: " + freePageCount());
        }
        messageExchange.removePcb(m.getSenderPid());
        scheduleNext();
    }

    // Gives back every page the process still holds. Returns how many.
    private int releaseAll(PCB pcb) {
        int released = 0;
        for (PCB.Allocation a : pcb.getAllocations()) {
            for (int p : a.pages()) {
                pageInUse[p] = false;
            }
            released += a.pages().length;
        }
        pcb.getAllocations().clear();
        return released;
    }

    private PCB runningPcb() {
        return messageExchange.getPcbs()[lastScheduled];
    }

    // round-robin: resume the scan after the last process started, wrapping around, skipping the Kernel
    private void scheduleNext() {
        PCB[] pcbs = messageExchange.getPcbs();
        for (int i = 1; i <= pcbs.length; i++) {
            int index = (lastScheduled + i) % pcbs.length;
            PCB pcb = pcbs[index];
            if (pcb == null || pcb.getPid() == 0) continue; // empty slot, or the Kernel itself
            if (pcb.getState() == PCB.ProcessState.runnable && pcb.getProcess() instanceof UserProcess) {
                lastScheduled = index;
                // install this process's memory before it runs
                Hardware.getInstance().remap(buildMappings(pcb));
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

    private int freePageCount() {
        int count = 0;
        for (boolean page : pageInUse) {
            if (!page) {
                count++;
            }
        }
        return count;
    }

    private void handleAllocate(Message m) {
        PCB pcb = messageExchange.findPcbByPid(m.getSenderPid());
        int count = (Integer) m.getData()[0];

        if (count <= 0) {
            sendMessage(new Message(m.getSenderPid(), KernelMessageType.allocateFailed.ordinal(), "bad page count: " + count));
            return;
        }

        int[] pages = new int[count];
        int found = 0;
        for (int i = 0; i < pageInUse.length && found < count; i++) {
            if (!pageInUse[i]) {
                pages[found++] = i;
            }
        }
        if (found < count) {
            sendMessage(new Message(m.getSenderPid(), KernelMessageType.allocateFailed.ordinal(), "only " + freePageCount() + " pages free"));
            return;
        }

        for (int p : pages) {
            pageInUse[p] = true;
        }
        int vAddress = pcb.reserveVirtual(count);
        pcb.addAllocation(new PCB.Allocation(vAddress, pages));
        // map the new pages before it can use them
        if (pcb == runningPcb()) {
            Hardware.getInstance().remap(buildMappings(pcb));
        }
        sendMessage(new Message(m.getSenderPid(), KernelMessageType.allocate.ordinal(), vAddress));

        System.out.println("Kernel: " + pcb.getProcess().getName() + " allocated " + count + " pages at v" + vAddress
            + " " + Arrays.toString(pages) + ", free pages: " + freePageCount());
    }

    private void handleFree(Message m) {
        PCB pcb = messageExchange.findPcbByPid(m.getSenderPid());
        int vAddress = (Integer) m.getData()[0];
        String name = pcb.getProcess().getName();

        PCB.Allocation a = pcb.removeAllocation(vAddress);
        if (a == null) {
            System.out.println("Kernel: " + name + " freed v" + vAddress + " but has no allocation there");
            sendMessage(new Message(m.getSenderPid(), KernelMessageType.freeFailed.ordinal(), "no allocation at v" + vAddress));
            return;
        }
        for (int p : a.pages()) {
            pageInUse[p] = false;
        }
        // free() calls remap() and make the freed addresses fault from now on
        if (pcb == runningPcb()) {
            Hardware.getInstance().remap(buildMappings(pcb));
        }
        // free now replies. the sender waits here, so it can't be using Hardware while we remap
        sendMessage(new Message(m.getSenderPid(), KernelMessageType.free.ordinal(), vAddress));
        System.out.println("Kernel: " + name + " freed v" + vAddress + ", free pages: " + freePageCount());
    }

    private Mapping[] buildMappings(PCB pcb) {
        ArrayList<Mapping> result = new ArrayList<>();
        for (PCB.Allocation a : pcb.getAllocations()) {
            for (int i = 0; i < a.pages().length; i++) {
                result.add(new Mapping(a.vAddress() + i * MemoryConfig.PAGE_SIZE, a.pages()[i] * MemoryConfig.PAGE_SIZE));
            }
        }
        return result.toArray(new Mapping[0]);
    }
}
