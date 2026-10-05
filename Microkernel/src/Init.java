// Starts everything the system should run at startup, then exits
public class Init extends UserProcess {
    public Init() {
        super("Init");
    }

    @Override
    public void run() {
        // Console first, so it is registered before HelloWorld and GoodbyeWorld ask to locate it
        sendMessage(new Message(0, Kernel.KernelMessageType.createProcess.ordinal(), new Console()));
        cooperate();
        sendMessage(new Message(0, Kernel.KernelMessageType.createProcess.ordinal(), new HelloWorld()));
        cooperate();
        sendMessage(new Message(0, Kernel.KernelMessageType.createProcess.ordinal(), new GoodbyeWorld()));
        cooperate();

        sendMessage(new Message(0, Kernel.KernelMessageType.exit.ordinal()));
    }
}
