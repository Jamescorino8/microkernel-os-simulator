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
    private static String result;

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

    public static String csvHeader() {
        return MemoryConfig.csvHeader() + ",l1_cycles,l2_cycles,l3_cycles,mem_cycles,tlb_cycles,total_cycles"
                + ",l1_tr,l2_tr,l3_tr,tlb_tr,total_tr,remaps";
    }

    public static String result() {
        return result;
    }

    // the last one to finish snapshots the counters before its exit triggers another remap
    private static synchronized void finished() {
        if (done.getCount() == 1) {
            Hardware hw = Hardware.getInstance();
            long[] cycles = hw.cycleCounts();
            long[] transistors = hw.transistorCounts();
            long remaps = hw.getRemaps();
            long totalCycles = 0;
            for (long c : cycles) {
                totalCycles += c;
            }
            long totalTransistors = 0;
            for (long t : transistors) {
                totalTransistors += t;
            }
            report = hw.timingReport() + "\n" + hw.transistorReport() + "\nRemaps: " + remaps;
            StringBuilder row = new StringBuilder(MemoryConfig.csvValues());
            for (long c : cycles) {
                row.append(',').append(c);
            }
            row.append(',').append(totalCycles);
            for (long t : transistors) {
                row.append(',').append(t);
            }
            row.append(',').append(totalTransistors).append(',').append(remaps);
            result = row.toString();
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
