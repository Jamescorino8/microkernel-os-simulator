import java.util.Random;
import java.util.concurrent.CountDownLatch;

public class Benchmark extends UserProcess {
    public enum Pattern { SEQUENTIAL, RANDOM }

    public static final String[] ALL = {"sequential", "random", "long", "short", "big", "small"};

    private final Pattern pattern;
    private final int footprint;
    private final long steps;
    private final Random random = new Random(412);

    private static CountDownLatch done;
    private static String report;

    public Benchmark(String name, Pattern pattern, int footprint, long steps) {
        super(name);
        this.pattern = pattern;
        this.footprint = footprint;
        this.steps = steps;
    }

    public static Benchmark preset(String name) {
        return switch (name) {
            case "sequential" -> new Benchmark(name, Pattern.SEQUENTIAL, 1024, 2_000_000);
            case "random" -> new Benchmark(name, Pattern.RANDOM, 1024, 2_000_000);
            case "long" -> new Benchmark(name, Pattern.SEQUENTIAL, 1024, 20_000_000);
            case "short" -> new Benchmark(name, Pattern.SEQUENTIAL, 1024, 20_000);
            case "big" -> new Benchmark(name, Pattern.RANDOM, 8192, 2_000_000);
            case "small" -> new Benchmark(name, Pattern.RANDOM, 64, 2_000_000);
            default -> throw new IllegalArgumentException("unknown benchmark: " + name);
        };
    }

    public static void expect(int count) {
        done = new CountDownLatch(count);
    }

    public static String awaitReport() throws InterruptedException {
        done.await();
        return report;
    }

    // the last one to finish snapshots the counters before its exit triggers another remap
    private static synchronized void finished() {
        if (done.getCount() == 1) {
            Hardware hw = Hardware.getInstance();
            report = hw.timingReport() + "\n" + hw.transistorReport() + "\nRemaps: " + hw.getRemaps();
        }
        done.countDown();
    }

    @Override
    public void run() {
        int pages = (footprint + MemoryConfig.PAGE_SIZE - 1) / MemoryConfig.PAGE_SIZE;
        int base = allocate(pages);
        if (base == -1) {
            System.out.println(getName() + " FAIL: could not allocate " + pages + " pages");
            finished();
            sendMessage(new Message(0, Kernel.KernelMessageType.exit.ordinal()));
            return;
        }
        for (long step = 0; step < steps; step++) {
            int address = base + (pattern == Pattern.SEQUENTIAL ? (int) (step % footprint) : random.nextInt(footprint));
            int value = load(address);
            store(address, value + 1);
            cooperate();
        }
        System.out.println(getName() + " done: " + steps + " steps");
        finished();
        sendMessage(new Message(0, Kernel.KernelMessageType.exit.ordinal()));
    }
}
