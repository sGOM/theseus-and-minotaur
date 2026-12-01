package minotaur.bench;

import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.profile.GCProfiler;
import org.openjdk.jmh.results.format.ResultFormatType;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.options.OptionsBuilder;
import org.openjdk.jmh.runner.options.TimeValue;

/**
 * 시간과 할당량을 잰다. 솔버마다 results/jmh/에 결과를 남기므로 중단되면 남은 솔버만 다시 재면 된다.
 * 인자: [0] 쉼표로 나열한 솔버(비면 전체와 v1), [1] "quick"이면 짧게 돌아 동작만 확인한다(build/에 쓴다).
 */
public final class BenchMain {

    private BenchMain() {}

    public static void main(String[] args) throws Exception {
        boolean quick = args.length > 1 && args[1].equals("quick");
        var plan = BenchPlan.of(args.length > 0 ? args[0] : "", Corpus.read(Path.of("corpus.csv")));
        Path out = quick ? Path.of("build/jmh-quick") : Path.of("results/jmh");
        BenchPlan.run(plan, Path.of("build/jmh-tmp"), out, (solver, mazes, file) ->
                new Runner(new OptionsBuilder()
                        .include(SolveBenchmark.class.getName())
                        .mode(Mode.AverageTime)
                        .timeUnit(TimeUnit.MICROSECONDS)
                        .param("solver", solver)
                        .param("mazes", mazes.toArray(String[]::new))
                        .forks(quick ? 1 : 3)
                        .warmupIterations(quick ? 1 : 3)
                        .warmupTime(TimeValue.milliseconds(quick ? 100 : 1000))
                        .measurementIterations(quick ? 1 : 5)
                        .measurementTime(TimeValue.milliseconds(quick ? 100 : 1000))
                        .jvmArgs(BenchPlan.jvmArgs())
                        .addProfiler(GCProfiler.class)
                        .shouldFailOnError(true)
                        .resultFormat(ResultFormatType.JSON)
                        .result(file.toString())
                        .build()).run());
    }
}
