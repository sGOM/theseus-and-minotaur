package minotaur.bench;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import minotaur.core.Puzzle;
import minotaur.solver.Solver;
import minotaur.solver.Solvers;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.OperationsPerInvocation;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.infra.Blackhole;
import org.example.Solution;

/** 한 무리의 미로 10개를 모두 푸는 시간을 재고 미로당 값으로 나눈다. 파라미터는 BenchMain이 채운다. */
@State(Scope.Benchmark)
public class SolveBenchmark {

    @Param("bfs-hash")
    public String solver;

    /** 무리와 크기. 예: hard-64 */
    @Param("hard-8")
    public String mazes;

    /** 미로 하나를 푸는 일. v1은 자료구조 변환을 준비 단계에서 끝내 풀이만 잰다. */
    private interface Task {
        Object run();
    }

    private Task[] tasks;

    @Setup(Level.Trial)
    public void setup() throws IOException {
        List<Puzzle> puzzles = Corpus.read(Path.of("corpus.csv")).stream()
                .filter(c -> BenchPlan.key(c).equals(mazes)).map(Corpus.Case::puzzle).toList();
        if (puzzles.size() != Corpus.PER_GROUP) {
            throw new IllegalStateException(mazes + ": 미로가 " + puzzles.size() + "개");
        }
        tasks = puzzles.stream().map(this::task).toArray(Task[]::new);
    }

    private Task task(Puzzle p) {
        if (solver.equals(BenchPlan.V1)) {
            Solution v1 = V1Bfs.convert(p);
            return v1::bfsSolution;
        }
        Solver s = Solvers.select(solver).get(0).factory().get();
        return () -> s.solve(p);
    }

    @Benchmark
    @OperationsPerInvocation(Corpus.PER_GROUP)
    public void solve(Blackhole bh) {
        for (Task t : tasks) bh.consume(t.run());
    }
}
