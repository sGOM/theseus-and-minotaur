package minotaur.bench;

import java.io.IOException;
import java.nio.file.Path;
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

/** 한 무리의 미로 10개를 모두 푸는 시간을 재고 미로당 값으로 나눈다. 파라미터는 BenchMain이 채운다. */
@State(Scope.Benchmark)
public class SolveBenchmark {

    static final String V1 = "v1-bfs";

    @Param("bfs-hash")
    public String solver;

    /** 무리와 크기. 예: hard-64 */
    @Param("hard-8")
    public String mazes;

    private Solver subject;
    private Puzzle[] puzzles;

    @Setup(Level.Trial)
    public void setup() throws IOException {
        puzzles = Corpus.read(Path.of("corpus.csv")).stream()
                .filter(c -> key(c).equals(mazes)).map(Corpus.Case::puzzle).toArray(Puzzle[]::new);
        if (puzzles.length != Corpus.PER_GROUP) {
            throw new IllegalStateException(mazes + ": 미로가 " + puzzles.length + "개");
        }
        subject = solver.equals(V1) ? new V1Bfs() : Solvers.select(solver).get(0).factory().get();
    }

    static String key(Corpus.Case c) {
        return c.group() + "-" + c.size();
    }

    @Benchmark
    @OperationsPerInvocation(Corpus.PER_GROUP)
    public void solve(Blackhole bh) {
        for (Puzzle p : puzzles) bh.consume(subject.solve(p));
    }
}
