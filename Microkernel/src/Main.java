import java.util.Arrays;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        System.out.println(MemoryConfig.describe());
        String bench = System.getProperty("bench");
        if (bench == null) {
            Process[] startupProcesses = {
                    new Idle(),
                    new Init()
            };
            new Kernel(startupProcesses);
            return;
        }

        String[] names = bench.equals("all") ? Benchmark.ALL : bench.split(",");
        for (String name : names) {
            if (!Arrays.asList(Benchmark.ALL).contains(name)) {
                throw new IllegalArgumentException("unknown benchmark: " + name + ", expected one of " + Arrays.toString(Benchmark.ALL));
            }
        }
        Benchmark.expect(names.length);
        Process[] processes = new Process[names.length + 1];
        processes[0] = new Idle();
        for (int i = 0; i < names.length; i++) {
            processes[i + 1] = Benchmark.preset(names[i]);
        }
        new Kernel(processes);
        System.out.println(Benchmark.awaitReport());
        System.out.println("RESULT," + Benchmark.result());
        System.exit(0);
    }
}
