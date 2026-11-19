import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;

public class PCB {
    public enum ProcessState {
        outboxFull, inboxEmpty, quantumExpired, runnable
    }

    // One allocate() call: its start in this process's virtual space, and the physical pages behind it.
    // Kept whole so one free(vAddress) releases all of it, like malloc/free.
    public record Allocation(int vAddress, int[] pages) {
    }

    private static int nextPid = 0; // shared for all PCBs

    private int pid;
    private Process process;
    private LinkedList<Message> backlog; // messages MessageExchange couldn't deliver
    private volatile ProcessState state; // written by MessageExchange and Kernel threads

    private final ArrayList<Allocation> allocations = new ArrayList<>(); // only the Kernel thread touches these
    private int nextVirtualAddress = 0; // where the next allocation starts; never reused, even after free

    public PCB(Process process) {
        this.pid = nextPid++;
        this.process = process;
        this.backlog = new LinkedList<>();
        this.state = ProcessState.runnable;
    }

    protected int getPid() {
        return pid;
    }

    protected Process getProcess() {
        return process;
    }

    protected LinkedList<Message> getBacklog() {
        return backlog;
    }

    public ProcessState getState() {
        return state;
    }

    public void setState(ProcessState state) {
        this.state = state;
    }

    // Returns the start of a new virtual range big enough for pages
    protected int reserveVirtual(int pages) {
        int start = nextVirtualAddress;
        nextVirtualAddress += pages * MemoryConfig.PAGE_SIZE;
        return start;
    }

    protected void addAllocation(Allocation a) {
        allocations.add(a);
    }

    // Removes and returns the allocation starting at vAddress, or null.
    protected Allocation removeAllocation(int vAddress) {
        Iterator<Allocation> it = allocations.iterator();
        while (it.hasNext()) {
            Allocation a = it.next();
            if (a.vAddress() == vAddress) {
                it.remove();
                return a;
            }
        }
        return null;
    }

    protected List<Allocation> getAllocations() {
        return allocations;
    }
}
