public class Console extends UserProcess {
    public Console() {
        super("Console");
    }

    @Override
    public void run() {
        while (true) {
            Message m = getMessage();
            System.out.println(m.getData()[0]);
            cooperate();
        }
    }
}