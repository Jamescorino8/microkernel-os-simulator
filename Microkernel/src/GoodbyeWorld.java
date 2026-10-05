public class GoodbyeWorld extends UserProcess {
    public GoodbyeWorld() {
        super("GoodbyeWorld");
    }

    @Override
    public void run() {
        var locateMsg = new Message(0, Kernel.KernelMessageType.locate.ordinal(), "Console");
        sendMessage(locateMsg);

        Message reply = getMessage();
        int consolePid = (int) reply.getData()[0];

        System.out.println(getName() + " Located Console, pid:" + consolePid);

        for (int i = 1; i <= 99; i++) {
            sendMessage(new Message(consolePid, 0, "Goodbye World " + i));
            cooperate();
        }

        sendMessage(new Message(0, Kernel.KernelMessageType.exit.ordinal()));
    }
}