public class Main {
    public static void main(String[] args) {
        Process[] startupProcesses = {
                new Idle(),
                new Init()
        };
        new Kernel(startupProcesses);
    }
}