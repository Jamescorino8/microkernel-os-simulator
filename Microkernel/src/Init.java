// Starts everything the system should run at startup, then exits
public class Init extends UserProcess {
    public Init() {
        super("Init");
    }

    @Override
    public void run() {
        sendMessage(new Message(0, Kernel.KernelMessageType.createProcess.ordinal(), new Console()));
        cooperate();
        sendMessage(new Message(0, Kernel.KernelMessageType.createProcess.ordinal(), new Disk()));
        cooperate();

        sendMessage(new Message(0, Kernel.KernelMessageType.createProcess.ordinal(), new DiskTest()));
        cooperate();

        sendMessage(new Message(0, Kernel.KernelMessageType.exit.ordinal()));
    }
}
