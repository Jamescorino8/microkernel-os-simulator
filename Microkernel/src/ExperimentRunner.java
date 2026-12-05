import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class ExperimentRunner {
    public record Experiment(String name, String... flags) {
    }

    private static final List<Experiment> EXPERIMENTS = List.of(
            new Experiment("default"),
            new Experiment("l1-direct", "l1.ways=1"),
            new Experiment("l1-256", "l1.size=256"),
            new Experiment("no-l2", "l2.size=0"),
            new Experiment("no-l3", "l3.size=0"),
            new Experiment("no-l2-l3", "l2.size=0", "l3.size=0"),
            new Experiment("l3-2048", "l3.size=2048"),
            new Experiment("line-4", "line.size=4"),
            new Experiment("line-16", "line.size=16"),
            new Experiment("lru", "policy=LRU"),
            new Experiment("random-policy", "policy=RANDOM"),
            new Experiment("tlb-8", "tlb.size=8"),
            new Experiment("tlb-32", "tlb.size=32"),
            new Experiment("q10", "quantum.ms=10"),
            new Experiment("q500", "quantum.ms=500"),
            new Experiment("bigcache", "l3.size=4096"),
            new Experiment("bigcache-q10", "l3.size=4096", "quantum.ms=10"),
            new Experiment("bigcache-q500", "l3.size=4096", "quantum.ms=500"),
            new Experiment("candidate-a", "line.size=16", "tlb.size=32", "l2.size=0"),
            new Experiment("candidate-b", "line.size=16", "tlb.size=32", "l3.size=2048"),
            new Experiment("candidate-c", "line.size=16", "tlb.size=32", "l2.size=0", "l3.size=0"),
            new Experiment("final", "line.size=16", "tlb.size=32", "l2.size=0")
    );

    private static final long TIMEOUT_SECONDS = 180;

    public static void main(String[] args) throws IOException, InterruptedException {
        List<Experiment> chosen = new ArrayList<>();
        if (args.length == 0) {
            chosen.addAll(EXPERIMENTS);
        }
        for (String name : args) {
            Experiment match = EXPERIMENTS.stream().filter(e -> e.name().equals(name)).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("unknown experiment: " + name));
            chosen.add(match);
        }
        String[] benches = Arrays.copyOf(Benchmark.ALL, Benchmark.ALL.length + 1);
        benches[benches.length - 1] = "all";

        Path dir = Path.of("results");
        Files.createDirectories(dir.resolve("logs"));
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        Path csvPath = dir.resolve("results-" + stamp + ".csv");
        int done = 0;
        int total = chosen.size() * benches.length;

        try (PrintWriter csv = new PrintWriter(Files.newBufferedWriter(csvPath))) {
            csv.println("experiment,bench," + Benchmark.csvHeader() + ",wall_ms,status");
            csv.flush();
            for (Experiment e : chosen) {
                for (String bench : benches) {
                    String row = runOne(e, bench, dir.resolve("logs").resolve(e.name() + "-" + bench + ".log"));
                    csv.println(row);
                    csv.flush();
                    done++;
                    System.out.println("[" + done + "/" + total + "] " + e.name() + " " + bench + " "
                            + row.substring(row.lastIndexOf(',') + 1));
                }
            }
        }
        System.out.println("Wrote " + csvPath.toAbsolutePath());
    }

    private static String runOne(Experiment e, String bench, Path logFile) throws IOException, InterruptedException {
        List<String> command = new ArrayList<>();
        command.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
        for (String flag : e.flags()) {
            command.add("-D" + flag);
        }
        command.add("-Dbench=" + bench);
        command.add("-cp");
        command.add(System.getProperty("java.class.path"));
        command.add("Main");

        ProcessBuilder builder = new ProcessBuilder(command);
        builder.redirectErrorStream(true);
        builder.redirectOutput(logFile.toFile());

        long start = System.nanoTime();
        java.lang.Process child = builder.start();
        boolean finishedInTime = child.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        long wallMs = (System.nanoTime() - start) / 1_000_000;

        String resultLine = null;
        String status;
        if (!finishedInTime) {
            child.destroyForcibly().waitFor();
            status = "TIMEOUT";
        } else {
            resultLine = Files.readAllLines(logFile).stream()
                    .filter(line -> line.startsWith("RESULT,")).findFirst().orElse(null);
            status = resultLine == null ? "ERROR" : "OK";
        }

        String values;
        if (resultLine != null) {
            values = resultLine.substring("RESULT,".length());
        } else {
            values = ",".repeat(Benchmark.csvHeader().split(",").length - 1);
        }
        return e.name() + "," + bench + "," + values + "," + wallMs + "," + status;
    }
}
