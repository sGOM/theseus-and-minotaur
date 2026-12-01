package minotaur.bench;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import minotaur.solver.Result;
import minotaur.solver.Solver;
import minotaur.solver.Solvers;
import minotaur.solver.Stats;

/** 미로별 탐색량을 쓴다. 결정적이므로 다시 돌리면 파일이 같아야 한다. */
public final class CountRunner {

    private CountRunner() {}

    public static void main(String[] args) throws IOException {
        String names = args.length > 0 ? args[0] : "";
        // 일부만 돌린 결과가 커밋된 전체 결과를 덮어쓰지 않게 한다
        Path out = names.isBlank() ? Path.of("results/counts.csv") : Path.of("build/counts-partial.csv");
        StringBuilder s = new StringBuilder("solver,group,size,seed,moves,expanded,generated,peakOpen,setup\n");
        var cases = Corpus.read(Path.of("corpus.csv"));
        for (Solvers.Entry e : Solvers.select(names)) {
            Solver solver = e.factory().get();
            for (Corpus.Case c : cases) {
                Result r = solver.solve(c.puzzle());
                Stats t = r.stats();
                s.append(String.join(",", e.name(), c.group(), "" + c.size(), "" + c.seed(),
                        r.solved() ? "" + r.moves().length() : "", "" + t.expanded(), "" + t.generated(),
                        "" + t.peakOpen(), "" + t.setup())).append('\n');
            }
        }
        Files.createDirectories(out.getParent());
        Files.writeString(out, s);
        System.out.println(out + " 작성");
    }
}
