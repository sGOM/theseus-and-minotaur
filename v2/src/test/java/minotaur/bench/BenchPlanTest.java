package minotaur.bench;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import minotaur.solver.Solvers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BenchPlanTest {

    private static final List<Corpus.Case> CORPUS = corpus();

    private static List<Corpus.Case> corpus() {
        try {
            return Corpus.read(Path.of("corpus.csv"));
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    @Test
    void emptyMeansEverySolverAndV1() {
        Map<String, List<String>> plan = BenchPlan.of("", CORPUS);
        assertEquals(Solvers.ALL.size() + 1, plan.size());
        assertEquals(11, plan.get("bfs-hash").size());
        assertTrue(plan.get("bfs-hash").contains("hard-64"));
    }

    /** 한 연산이 1초를 넘는 조합은 재지 않는다. */
    @Test
    void slowSolversSkipLargeMazes() {
        Map<String, List<String>> plan = BenchPlan.of("", CORPUS);
        assertEquals(List.of("hard-8", "easy-8", "unsolvable-8", "hard-16", "easy-16", "unsolvable-16"),
                plan.get("bidirectional-alternate"));
        assertEquals(9, plan.get("v1-bfs").size());
        assertFalse(plan.get("v1-bfs").contains("hard-64"));
    }

    @Test
    void v1CanBeSelected() {
        assertEquals(List.of("v1-bfs", "bfs-hash"), List.copyOf(BenchPlan.of("v1-bfs, bfs-hash", CORPUS).keySet()));
    }

    @Test
    void unknownNameListsChoicesIncludingV1() {
        var ex = assertThrows(IllegalArgumentException.class, () -> BenchPlan.of("nope", CORPUS));
        assertTrue(ex.getMessage().contains("v1-bfs") && ex.getMessage().contains("astar-wall"), ex.getMessage());
        assertThrows(IllegalArgumentException.class, () -> BenchPlan.of(",", CORPUS));
    }

    /** 중간에 멈춰도 끝난 솔버의 결과는 남고, 기존 결과는 잘리지 않는다. */
    @Test
    void finishedResultsSurviveFailure(@TempDir Path dir) throws Exception {
        Path out = Files.createDirectories(dir.resolve("out"));
        Files.writeString(out.resolve("b.json"), "old");
        Map<String, List<String>> plan = new LinkedHashMap<>();
        for (String s : List.of("a", "b", "c")) plan.put(s, List.of("hard-8"));
        assertThrows(IllegalStateException.class, () -> BenchPlan.run(plan, dir.resolve("tmp"), out, (solver, mazes, file) -> {
            Files.writeString(file, "");
            if (solver.equals("b")) throw new IllegalStateException("중단");
            Files.writeString(file, "new " + solver);
        }));
        assertEquals("new a", Files.readString(out.resolve("a.json")));
        assertTrue(Files.readString(out.resolve("a.env.txt")).contains("heap: " + BenchPlan.HEAP));
        assertEquals("old", Files.readString(out.resolve("b.json")));
        assertFalse(Files.exists(out.resolve("c.json")));
    }

    @Test
    void environmentMatchesForkArguments() {
        List<String> args = List.of(BenchPlan.jvmArgs());
        assertTrue(args.contains("-Xmx" + BenchPlan.HEAP) && args.contains("-XX:+UseG1GC"), args.toString());
        String env = BenchPlan.environment();
        for (String key : List.of("jvm: ", "os: ", "cpu: ", "cores: ", "ram: ", "gc: G1", "commit: ")) {
            assertTrue(env.contains(key), key + "\n" + env);
        }
    }
}
