import java.util.LinkedList;

public class PCB {
    private static int nextPid = 0; // shared for all PCBs

    private int pid;
    private Process process;
    private LinkedList<Message> backlog; // messages MessageExchange couldn't deliver

    public PCB(Process process) {
        this.pid = nextPid++;
        this.process = process;
        this.backlog = new LinkedList<>();
    }

    protected int getPid() { return pid; }
    protected Process getProcess() { return process; }
    protected LinkedList<Message> getBacklog() { return backlog; }
}