package minotaur.gen;

import static org.junit.jupiter.api.Assertions.*;

import minotaur.core.Maze;
import minotaur.core.Puzzle;
import minotaur.core.Rules;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MazeGeneratorTest {

    /** 난수를 쓰는 순서가 바뀌면 깨진다. 설계 spike와 같은 미로라야 한다. */
    @Test
    void golden() {
        Puzzle p = MazeGenerator.generate(16, 16, 0.1, 42);
        assertEquals(98, p.theseus());
        assertEquals(207, p.minotaur());
        assertEquals(7, p.exit());
        long hash = 0xcbf29ce484222325L;
        for (int c = 0; c < p.maze().n(); c++) {
            int bits = 0;
            for (int dir = 0; dir < Rules.S; dir++) {
                if (p.maze().open(c, dir)) bits |= 1 << dir;
            }
            hash = (hash ^ bits) * 0x100000001b3L;
        }
        for (int v : new int[]{p.theseus(), p.minotaur(), p.exit()}) {
            hash = (hash ^ v) * 0x100000001b3L;
        }
        assertEquals(0x4402ebcf06e513f8L, hash);
    }

    @ParameterizedTest
    @CsvSource({"1,2", "2,1", "7,5", "64,3"})
    void everyCellIsReachable(int w, int h) {
        for (long seed = 0; seed < 50; seed++) {
            Puzzle p = MazeGenerator.generate(w, h, 0.1, seed);
            assertEquals(w * h, reachable(p.maze(), p.theseus()), "시드 " + seed);
        }
    }

    @Test
    void exitPointsOutward() {
        for (long seed = 0; seed < 200; seed++) {
            Puzzle p = MazeGenerator.generate(7, 5, 0.1, seed);
            assertFalse(p.maze().inside(p.exit(), p.exitDir()), "시드 " + seed);
        }
    }

    /** braid가 클수록 벽이 적다. 0이면 완전 미로라 통로가 정확히 n-1개다. */
    @Test
    void braidZeroIsPerfectMaze() {
        for (long seed = 0; seed < 20; seed++) {
            assertEquals(34, passages(MazeGenerator.generate(7, 5, 0, seed).maze()));
        }
        assertTrue(passages(MazeGenerator.generate(7, 5, 0.5, 3).maze()) > 34);
    }

    @Test
    void rejectsSingleCell() {
        assertThrows(IllegalArgumentException.class, () -> MazeGenerator.generate(1, 1, 0.1, 0));
    }

    private static int passages(Maze m) {
        int n = 0;
        for (int c = 0; c < m.n(); c++) {
            for (int dir : new int[]{Rules.R, Rules.D}) if (m.open(c, dir)) n++;
        }
        return n;
    }

    private static int reachable(Maze m, int start) {
        boolean[] seen = new boolean[m.n()];
        int[] queue = new int[m.n()];
        int head = 0, tail = 0;
        queue[tail++] = start;
        seen[start] = true;
        while (head < tail) {
            int c = queue[head++];
            for (int dir = 0; dir < Rules.S; dir++) {
                if (m.open(c, dir) && !seen[m.move(c, dir)]) {
                    seen[m.move(c, dir)] = true;
                    queue[tail++] = m.move(c, dir);
                }
            }
        }
        return tail;
    }
}
