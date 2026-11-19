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
        sendMessage(new Message(0, Kernel.KernelMessageType.createProcess.ordinal(), new FileSystem()));
        cooperate();

        sendMessage(new Message(0, Kernel.KernelMessageType.createProcess.ordinal(), new DiskTest()));
        cooperate();
        sendMessage(new Message(0, Kernel.KernelMessageType.createProcess.ordinal(), new FileSystemTest("FileSystemTestA", "alice")));
        cooperate();
        sendMessage(new Message(0, Kernel.KernelMessageType.createProcess.ordinal(), new FileSystemTest("FileSystemTestB", "bob")));
        cooperate();
        sendMessage(new Message(0, Kernel.KernelMessageType.createProcess.ordinal(), new AllocTest()));
        cooperate();
        sendMessage(new Message(0, Kernel.KernelMessageType.createProcess.ordinal(), new SegfaultTest()));
        cooperate();

        sendMessage(new Message(0, Kernel.KernelMessageType.exit.ordinal()));
    }
}
