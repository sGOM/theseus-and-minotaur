package minotaur.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PuzzleTest {

    static final String LINE = """
            +--+--+--+
            |T     M
            +--+--+--+
            """;

    @Test
    void parse() {
        Puzzle p = Puzzle.parse(LINE);
        assertEquals(3, p.maze().w());
        assertEquals(1, p.maze().h());
        assertEquals(0, p.theseus());
        assertEquals(2, p.minotaur());
        assertEquals(2, p.exit());
        assertEquals(Rules.R, p.exitDir());
        assertTrue(p.maze().open(0, Rules.R));
        assertFalse(p.maze().open(0, Rules.D));
        assertFalse(p.maze().open(2, Rules.R), "출구는 통로가 아니다");
    }

    @Test
    void parseVerticalWallsAndTopExit() {
        Puzzle p = Puzzle.parse("""
                +--+  +
                |T |  |
                +  +--+
                |   M |
                +--+--+
                """);
        assertEquals(1, p.exit());
        assertEquals(Rules.U, p.exitDir());
        assertFalse(p.maze().open(0, Rules.R));
        assertTrue(p.maze().open(0, Rules.D));
        assertFalse(p.maze().open(1, Rules.D));
        assertTrue(p.maze().open(3, Rules.L));
        assertEquals(3, p.minotaur());
    }

    @Test
    void rejectsNoExit() {
        rejects(() -> Puzzle.parse("+--+--+\n|T  M |\n+--+--+\n"));
    }

    @Test
    void rejectsTwoExits() {
        rejects(() -> Puzzle.parse("+--+--+\n T  M\n+--+--+\n"));
    }

    @Test
    void rejectsMissingTheseus() {
        rejects(() -> Puzzle.parse("+--+--+\n|   M\n+--+--+\n"));
    }

    @Test
    void rejectsSameCell() {
        rejects(() -> new Puzzle(line(2), 1, 1, 1, Rules.R));
    }

    @Test
    void rejectsExitTowardInside() {
        rejects(() -> new Puzzle(line(2), 0, 1, 0, Rules.R));
    }

    @Test
    void rejectsPositionOutsideGrid() {
        rejects(() -> new Puzzle(line(2), 0, 2, 1, Rules.R));
    }

    @Test
    void rejectsOneSidedWall() {
        rejects(() -> new Maze(2, 1, new byte[]{1 << Rules.R, 0}));
    }

    @Test
    void rejectsPassageOutsideGrid() {
        rejects(() -> new Maze(2, 1, new byte[]{1 << Rules.U, 0}));
    }

    @Test
    void rejectsTooManyCells() {
        rejects(() -> new Maze(46341, 1, new byte[46341]));
    }

    @Test
    void rejectsOverflowingSize() {
        rejects(() -> new Maze(65536, 65536, new byte[0])); // w * h는 int에서 0이 된다
    }

    @Test
    void rejectsWrongLength() {
        rejects(() -> new Maze(2, 1, new byte[1]));
    }

    private static Maze line(int w) {
        byte[] open = new byte[w];
        for (int c = 0; c + 1 < w; c++) {
            open[c] |= 1 << Rules.R;
            open[c + 1] |= 1 << Rules.L;
        }
        return new Maze(w, 1, open);
    }

    private static void rejects(Runnable r) {
        assertThrows(IllegalArgumentException.class, r::run);
    }
}
