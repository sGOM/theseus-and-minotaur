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
}
