public class Main {
    public static void main(String[] args) {
        Process[] startupProcesses = {
                new HelloWorld(),
                new GoodbyeWorld(),
                new Console()
        };
        new Kernel(startupProcesses);
    }
}