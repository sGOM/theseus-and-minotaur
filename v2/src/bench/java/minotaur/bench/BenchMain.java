package minotaur.bench;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;
import minotaur.solver.Solvers;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.profile.GCProfiler;
import org.openjdk.jmh.results.format.ResultFormatType;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.RunnerException;
import org.openjdk.jmh.runner.options.OptionsBuilder;
import org.openjdk.jmh.runner.options.TimeValue;

/**
 * 시간과 할당량을 잰다. 인자 없이 돌린 전체 측정만 results/에 쓴다.
 * 인자: [0] 쉼표로 나열한 솔버(비면 전체와 v1), [1] "quick"이면 짧게 돌아 동작만 확인한다.
 */
public final class BenchMain {

    private BenchMain() {}

    public static void main(String[] args) throws IOException, RunnerException {
        String names = args.length > 0 ? args[0] : "";
        boolean quick = args.length > 1 && args[1].equals("quick");
        boolean full = names.isBlank() && !quick;
        List<String> solvers = Solvers.select(names).stream().map(Solvers.Entry::name).toList();
        List<String> all = mazes(Integer.MAX_VALUE);

        Path dir = Path.of(full ? "results" : "build");
        Files.createDirectories(dir);
        if (full) Files.writeString(dir.resolve("env.txt"), environment());
        String suffix = full ? "" : quick ? "-quick" : "-partial";
        run(solvers, all, quick, dir.resolve("jmh" + suffix + ".json"));
        if (names.isBlank()) { // v1은 객체를 복사하며 풀어 64×64가 너무 오래 걸린다
            run(List.of(SolveBenchmark.V1), mazes(32), quick, dir.resolve("jmh-v1" + suffix + ".json"));
        }
    }

    private static void run(List<String> solvers, List<String> mazes, boolean quick, Path out) throws RunnerException {
        new Runner(new OptionsBuilder()
                .include(SolveBenchmark.class.getName())
                .mode(Mode.AverageTime)
                .timeUnit(TimeUnit.MICROSECONDS)
                .param("solver", solvers.toArray(String[]::new))
                .param("mazes", mazes.toArray(String[]::new))
                .forks(quick ? 1 : 3)
                .warmupIterations(quick ? 1 : 3)
                .warmupTime(TimeValue.milliseconds(quick ? 100 : 1000))
                .measurementIterations(quick ? 1 : 5)
                .measurementTime(TimeValue.milliseconds(quick ? 100 : 1000))
                .jvmArgs("-Xms4g", "-Xmx4g")
                .addProfiler(GCProfiler.class)
                .shouldFailOnError(true)
                .resultFormat(ResultFormatType.JSON)
                .result(out.toString())
                .build()).run();
    }

    private static List<String> mazes(int maxSize) throws IOException {
        return Corpus.read(Path.of("corpus.csv")).stream()
                .filter(c -> c.size() <= maxSize).map(SolveBenchmark::key).distinct().toList();
    }

    private static String environment() {
        return String.join("\n",
                "jvm: " + System.getProperty("java.vm.name") + " " + System.getProperty("java.vm.version"),
                "os: " + System.getProperty("os.name") + " " + System.getProperty("os.version"),
                "cpu: " + System.getenv().getOrDefault("PROCESSOR_IDENTIFIER", "unknown"),
                "cores: " + Runtime.getRuntime().availableProcessors(),
                "jmh: fork 3, warmup 3x1s, measurement 5x1s, -Xms4g -Xmx4g", "");
    }
}
