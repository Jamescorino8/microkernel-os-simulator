public class Console extends Process {
    public Console() {
        super("Console");
    }

    @Override
    public void run() {
        while (true) {
            Message m = getMessage();
            System.out.println(m.getData()[0]);
        }
    }
}