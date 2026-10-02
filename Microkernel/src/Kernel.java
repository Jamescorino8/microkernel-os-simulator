public class Kernel extends Process {
    public enum KernelMessageType {
        createProcess, locate, reschedule
    }

    private MessageExchange messageExchange;

    public Kernel(Process[] startupProcesses) {
        super("kernel");
        this.messageExchange = new MessageExchange(); // starts MessageExchange's thread

        messageExchange.registerProcess(new PCB(this)); // first PCB created , PID 0

        for (Process p : startupProcesses) {
            messageExchange.registerProcess(new PCB(p)); // PIDs assigned in array order
        }
    }

    @Override
    public void run() {
        while (true) {
            Message m = getMessage(); // blocks until a message arrives

            if (m.getWhat() == KernelMessageType.createProcess.ordinal()) {
                handleCreateProcess(m);
            } else if (m.getWhat() == KernelMessageType.locate.ordinal()) {
                handleLocate(m);
            }
        }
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
