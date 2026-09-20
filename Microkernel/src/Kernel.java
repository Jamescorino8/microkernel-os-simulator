public class Kernel extends Process {
    public enum KernelMessageType {
        createProcess, locate
    }
    private MessageExchange messageExchange;

    public Kernel(Process[] startupProcesses) {
        super("kernel");
        this.messageExchange = new MessageExchange();

        messageExchange.registerProcess(new PCB(this));

        for (Process p : startupProcesses) {
            messageExchange.registerProcess(new PCB(p));
        }

    }

    @Override
    public void run() {
        while (true) {
            Message m = getMessage();

            if (m.getWhat() == KernelMessageType.createProcess.ordinal()) {
                handleCreateProcess(m);
            } else if (m.getWhat() == KernelMessageType.locate.ordinal()) {
                handleLocate(m);
            }
        }
    }

    private void handleCreateProcess(Message m) {
        Process newProcess = (Process) m.getData()[0];
        messageExchange.registerProcess(new PCB(newProcess));
    }

    private void handleLocate(Message m) {
        String targetName = (String) m.getData()[0];
        PCB found = messageExchange.findPcbByName(targetName);

        if (found != null) {
            Message reply = new Message(m.getSenderPid(), KernelMessageType.locate.ordinal(), found.getPid());
            sendMessage(reply);
        }
    }
}