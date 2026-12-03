public class Main {
    public static void main(String[] args) {
        System.out.println(MemoryConfig.describe());
        Process[] startupProcesses = {
                new Idle(),
                new Init()
        };
        new Kernel(startupProcesses);
    }
}