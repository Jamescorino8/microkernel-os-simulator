// Always runnable, so the Kernel has something to run when every other process is waiting
public class Idle extends UserProcess {
    public Idle() {
        super("Idle");
    }

    @Override
    public void run() {
        while (true) {
            cooperate();
            try {
                Thread.sleep(1);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
