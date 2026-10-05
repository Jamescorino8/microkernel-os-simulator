import java.util.LinkedList;

public class PCB {
    public enum ProcessState {
        outboxFull, inboxEmpty, quantumExpired, runnable
    }

    private static int nextPid = 0; // shared for all PCBs

    private int pid;
    private Process process;
    private LinkedList<Message> backlog; // messages MessageExchange couldn't deliver
    private volatile ProcessState state; // written by MessageExchange and Kernel threads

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
}
