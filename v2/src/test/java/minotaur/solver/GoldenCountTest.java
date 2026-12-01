package minotaur.solver;

import static org.junit.jupiter.api.Assertions.*;

import minotaur.core.Maze;
import minotaur.core.Puzzle;
import minotaur.core.Rules;
import minotaur.gen.MazeGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** 설계 spike에서 얻은 기준값. 이웃 순서나 동점 규칙이 어긋나면 깨진다. 기준값을 고치지 않는다. */
class GoldenCountTest {

    static Puzzle maze(int size, long seed) {
        return MazeGenerator.generate(size, size, 0.1, seed);
    }

    static Result solve(String solver, Puzzle p) {
        return Solvers.select(solver).get(0).factory().get().solve(p);
    }

    @ParameterizedTest
    @CsvSource({"8,292", "16,367", "32,394"})
    void solvableOutOf400(int size, int expected) {
        int solved = 0;
        for (long seed = 0; seed < 400; seed++) if (solve("bfs-hash", maze(size, seed)).solved()) solved++;
        assertEquals(expected, solved);
    }

    @ParameterizedTest
    @CsvSource({"8,6,31,225", "8,19,12,122", "16,11,68,307", "16,20,115,461", "32,64,48,962", "32,70,74,2403"})
    void bfsExpanded(int size, long seed, int length, int expanded) {
        Result hash = solve("bfs-hash", maze(size, seed)), dense = solve("bfs-dense", maze(size, seed));
        assertEquals(length, hash.moves().length());
        assertEquals(expanded, hash.stats().expanded());
        assertEquals(hash, dense);
    }

    /** 손으로 센 값. 0-1 | 2-3 복도에서 미노타우로스는 첫 턴에 3→2로 와서 벽에 막힌다. */
    @Test
    void bfsStatsByHand() {
        byte[] open = {1 << Rules.R, 1 << Rules.L, 1 << Rules.R, 1 << Rules.L};
        Puzzle p = new Puzzle(new Maze(4, 1, open), 0, 3, 3, Rules.R);
        // (t0,m3)을 펼치면 (t1,m2), (t0,m2)가 생기고 그 뒤로는 새 상태가 없다
        assertEquals(new Stats(3, 3, 2, 0), solve("bfs-hash", p).stats());
    }

    @ParameterizedTest
    @CsvSource({
        "8,6,219,145,93,98,31,106,37",     "8,19,113,21,19,19,12,21,12",
        "16,11,314,235,126,126,68,126,68", "16,20,453,420,236,229,115,192,117",
        "32,64,962,281,127,131,48,134,48", "32,70,2448,687,237,220,76,189,84"})
    void bestFirstExpanded(int size, long seed, int dijkstra, int manhattan, int wall,
                           int wastar, int wastarLength, int greedy, int greedyLength) {
        Puzzle p = maze(size, seed);
        assertEquals(dijkstra, solve("dijkstra-bucket", p).stats().expanded());
        assertEquals(manhattan, solve("astar-manhattan", p).stats().expanded());
        assertEquals(wall, solve("astar-wall", p).stats().expanded());
        assertEquals(wastar, solve("wastar2-wall", p).stats().expanded());
        assertEquals(wastarLength, solve("wastar2-wall", p).moves().length());
        assertEquals(greedy, solve("greedy-wall", p).stats().expanded());
        assertEquals(greedyLength, solve("greedy-wall", p).moves().length());
    }

    @Test
    void variantsDoIdenticalWork() {
        for (long seed = 0; seed < 100; seed++) {
            Puzzle p = MazeGenerator.generate(12, 12, 0.1, seed);
            assertEquals(solve("dijkstra-bucket", p), solve("dijkstra-heap", p));
            assertEquals(solve("astar-wall", p), solve("astar-wall-heap", p));
            assertEquals(solve("astar-wall", p), solve("astar-wall-dense", p));
        }
    }

    @Test
    void setupIsReported() {
        Puzzle p = maze(8, 6);
        assertEquals(64, solve("astar-wall", p).stats().setup());
        assertEquals(0, solve("astar-manhattan", p).stats().setup());
        assertEquals(0, solve("dijkstra-bucket", p).stats().setup());
    }

    @ParameterizedTest
    @CsvSource({"8,6,31,213", "8,19,12,111", "16,11,68,304", "16,20,115,453", "32,64,48,951", "32,70,74,2378"})
    void bidirectionalExpanded(int size, long seed, int length, int expanded) {
        Result r = solve("bidirectional", maze(size, seed));
        assertEquals(length, r.moves().length());
        assertEquals(expanded, r.stats().expanded());
    }

    @Test
    void bitParallelCoversSameStates() {
        for (Puzzle p : SolverContractTest.puzzles()) {
            Result bits = solve("bit-parallel", p), bfs = solve("bfs-hash", p);
            if (bits.solved()) {
                assertTrue(bits.stats().expanded() <= bfs.stats().expanded());
            } else {
                assertEquals(bfs.stats().expanded(), bits.stats().expanded());
                assertEquals(bfs.stats().generated(), bits.stats().generated());
            }
            assertEquals(0, bits.stats().setup() % p.maze().n());
        }
    }

    @Test
    void wordBoundaryWidths() {
        for (int w : new int[]{63, 64, 65, 128}) {
            for (long seed = 0; seed < 30; seed++) {
                Puzzle p = MazeGenerator.generate(w, 4, 0.1, seed);
                Result bits = solve("bit-parallel", p), bfs = solve("bfs-hash", p);
                assertEquals(bfs.solved(), bits.solved());
                if (bfs.solved()) assertEquals(bfs.moves().length(), bits.moves().length());
            }
        }
    }

    /** 교대형은 뒤쪽도 펼치므로 확장이 훨씬 많다. 기준값은 별도로 쓴 진단 코드에서 얻었다. */
    @ParameterizedTest
    @CsvSource({"8,6,31,1948", "8,19,12,635", "16,11,68,32620", "16,20,115,39306", "32,64,48,152597"})
    void bidirectionalAlternateExpanded(int size, long seed, int length, int expanded) {
        Result r = solve("bidirectional-alternate", maze(size, seed));
        assertEquals(length, r.moves().length());
        assertEquals(expanded, r.stats().expanded());
    }
}
