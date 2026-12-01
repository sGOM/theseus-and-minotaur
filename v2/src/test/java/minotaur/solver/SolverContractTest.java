package minotaur.solver;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.stream.LongStream;
import java.util.stream.Stream;
import minotaur.bench.V1Bfs;
import minotaur.core.Maze;
import minotaur.core.Puzzle;
import minotaur.core.Rules;
import minotaur.gen.MazeGenerator;
import minotaur.store.HashTable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** 등록된 모든 솔버가 지켜야 하는 것. 새 솔버는 등록만 하면 여기서 검사받는다. */
class SolverContractTest {

    private static final Solver REFERENCE = new Bfs(HashTable::new);

    static List<Puzzle> puzzles() {
        return LongStream.range(0, 300)
                .mapToObj(s -> MazeGenerator.generate(5 + (int) (s % 8), 5 + (int) (s / 8 % 8), 0.1, s))
                .toList();
    }

    static Stream<Solvers.Entry> entries() {
        return Solvers.ALL.stream();
    }

    @Test
    void puzzlesIncludeUnsolvable() {
        long unsolvable = puzzles().stream().filter(p -> !REFERENCE.solve(p).solved()).count();
        assertTrue(unsolvable >= 10, "못 푸는 퍼즐 " + unsolvable + "개");
    }

    @ParameterizedTest
    @MethodSource("entries")
    void agreesWithReference(Solvers.Entry e) {
        puzzles().forEach(p -> check(e, p));
    }

    @ParameterizedTest
    @MethodSource("entries")
    void reusedInstanceGivesSameResult(Solvers.Entry e) {
        Solver shared = e.factory().get();
        List<Puzzle> puzzles = puzzles();
        for (int round = 0; round < 2; round++) {
            for (Puzzle p : puzzles) assertEquals(e.factory().get().solve(p), shared.solve(p));
        }
    }

    @ParameterizedTest
    @MethodSource("entries")
    void oddShapes(Solvers.Entry e) {
        int[][] sizes = {{1, 2}, {2, 1}, {1, 40}, {40, 1}, {64, 3}, {65, 3}, {3, 64}, {63, 2}};
        for (int[] s : sizes) {
            for (long seed = 0; seed < 20; seed++) check(e, MazeGenerator.generate(s[0], s[1], 0.1, seed));
        }
    }

    @ParameterizedTest
    @MethodSource("entries")
    void unreachableExit(Solvers.Entry e) {
        byte[] open = {1 << Rules.R, 1 << Rules.L, 1 << Rules.R, 1 << Rules.L}; // 0-1 | 2-3
        Result r = e.factory().get().solve(new Puzzle(new Maze(4, 1, open), 0, 3, 3, Rules.R));
        assertNull(r.moves());
        assertFalse(r.solved());
    }

    @ParameterizedTest
    @MethodSource("entries")
    void startOnExit(Solvers.Entry e) {
        byte[] open = {1 << Rules.R, 1 << Rules.L};
        Puzzle p = new Puzzle(new Maze(2, 1, open), 1, 0, 1, Rules.R);
        assertEquals("R", e.factory().get().solve(p).moves());
        assertTrue(Rules.replay(p, "R"));
    }

    /** v1은 독립적으로 쓰인 구현이라 규칙을 잘못 옮긴 오류를 잡는다. */
    @Test
    void v1AgreesWithBfs() {
        Solver v1 = new V1Bfs();
        for (Puzzle p : puzzles()) {
            Result ours = REFERENCE.solve(p), theirs = v1.solve(p);
            assertEquals(theirs.solved(), ours.solved());
            if (ours.solved()) {
                assertEquals(theirs.moves().length(), ours.moves().length());
                assertTrue(Rules.replay(p, theirs.moves()));
            }
        }
    }

    /** 벤치마크는 변환을 준비 단계에서 끝내고 같은 Solution을 반복해 푼다. */
    @Test
    void v1SolutionIsReusable() {
        for (Puzzle p : puzzles().subList(0, 50)) {
            var solution = V1Bfs.convert(p);
            String first = solution.bfsSolution();
            assertEquals(first.length(), solution.bfsSolution().length());
            assertEquals(new V1Bfs().solve(p).solved(), !first.equals("No solution!"));
        }
    }

    private static void check(Solvers.Entry e, Puzzle p) {
        Result ref = REFERENCE.solve(p), r = e.factory().get().solve(p);
        assertEquals(ref.solved(), r.solved(), () -> e.name() + ": 풀이 가능 여부가 다름");
        if (!r.solved()) return;
        assertTrue(Rules.replay(p, r.moves()), () -> e.name() + ": 탈출하지 못하는 수열 " + r.moves());
        if (e.bound() == 1) {
            assertEquals(ref.moves().length(), r.moves().length(), e.name());
        } else {
            assertTrue(r.moves().length() <= e.bound() * ref.moves().length(), e.name());
        }
    }
}
