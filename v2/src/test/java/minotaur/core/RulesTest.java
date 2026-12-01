package minotaur.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class RulesTest {

    @Test
    void horizontalFirst() {
        assertEquals(8, Rules.nextMinotaur(open3(), 6, 8));
    }

    @Test
    void horizontalThenVertical() {
        assertEquals(3, Rules.nextMinotaur(open3(), 1, 6)); // 1→0→3
    }

    @Test
    void verticalWhenBlocked() {
        assertEquals(4, Rules.nextMinotaur(wallBetween(0, 1), 0, 7)); // 막혀서 0→3, 이어서 가로 3→4
    }

    @Test
    void stopsWhenBothBlocked() {
        assertEquals(0, Rules.nextMinotaur(wallBetween(0, 1, 0, 3), 0, 8));
    }

    @Test
    void sameCellStays() {
        assertEquals(4, Rules.nextMinotaur(open3(), 4, 4));
    }

    @Test
    void movesUpAndLeft() {
        assertEquals(0, Rules.nextMinotaur(open3(), 4, 0)); // 4→3→0
        assertEquals(1, Rules.nextMinotaur(open3(), 7, 1)); // 7→4→1
    }

    @Test
    void replayEscapes() {
        Puzzle p = Puzzle.parse(PuzzleTest.LINE.replace("T     M", "M     T")); // T가 출구 칸
        assertTrue(Rules.replay(p, "R"));
        assertFalse(Rules.replay(p, ""), "못 나감");
        assertFalse(Rules.replay(p, "U"), "벽");
        assertFalse(Rules.replay(p, "RR"), "탈출 뒤에 남는 수");
        assertFalse(Rules.replay(p, "X"), "모르는 글자");
    }

    @Test
    void replayCaptured() {
        assertFalse(Rules.replay(Puzzle.parse(PuzzleTest.LINE), "RRR")); // 첫 수에 1에서 잡힘
    }

    @Test
    void replayMultipleTurns() {
        // 미노타우로스가 벽에 갇혀 있어 한 턴 기다렸다가 나간다
        Puzzle p = Puzzle.parse("""
                +--+--+--+
                |M |T
                +--+--+--+
                """);
        assertTrue(Rules.replay(p, "SRR"));
    }

    @Test
    void dirBetween() {
        assertEquals(Rules.R, Rules.dirBetween(open3(), 0, 1));
        assertEquals(Rules.L, Rules.dirBetween(open3(), 1, 0));
        assertEquals(Rules.D, Rules.dirBetween(open3(), 0, 3));
        assertEquals(Rules.U, Rules.dirBetween(open3(), 3, 0));
        assertEquals(Rules.S, Rules.dirBetween(open3(), 4, 4));
    }

    @Test
    void dirBetweenInOneWideMaze() {
        byte[] open = {1 << Rules.D, 1 << Rules.U};
        assertEquals(Rules.D, Rules.dirBetween(new Maze(1, 2, open), 0, 1)); // +1이 R이 아니다
    }

    /** 역방향 전이는 모든 칸을 훑어 얻은 것과 같아야 한다. */
    @Test
    void minotaurSourcesMatchesBruteForce() {
        for (long seed = 0; seed < 20; seed++) {
            Maze maze = minotaur.gen.MazeGenerator.generate(7, 5, 0.2, seed).maze();
            for (int t = 0; t < maze.n(); t++) {
                for (int m = 0; m < maze.n(); m++) {
                    int[] out = new int[13];
                    int count = Rules.minotaurSources(maze, m, t, out), expected = 0;
                    for (int from = 0; from < maze.n(); from++) {
                        if (Rules.nextMinotaur(maze, from, t) == m) assertEquals(from, out[expected++]);
                    }
                    assertEquals(expected, count);
                }
            }
        }
    }

    static Maze open3() {
        return wallBetween();
    }

    /** 열린 3×3에서 주어진 칸 쌍 사이만 막는다. */
    static Maze wallBetween(int... pairs) {
        byte[] open = new byte[9];
        for (int c = 0; c < 9; c++) {
            if (c % 3 < 2) { open[c] |= 1 << Rules.R; open[c + 1] |= 1 << Rules.L; }
            if (c < 6) { open[c] |= 1 << Rules.D; open[c + 3] |= 1 << Rules.U; }
        }
        for (int i = 0; i < pairs.length; i += 2) {
            int a = pairs[i], b = pairs[i + 1];
            int dir = b == a + 1 ? Rules.R : Rules.D;
            open[a] &= ~(1 << dir);
            open[b] &= ~(1 << (dir ^ 1));
        }
        return new Maze(3, 3, open);
    }
}
