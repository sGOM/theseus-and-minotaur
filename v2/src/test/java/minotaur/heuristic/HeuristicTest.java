package minotaur.heuristic;

import static org.junit.jupiter.api.Assertions.*;

import minotaur.core.Maze;
import minotaur.core.Puzzle;
import minotaur.core.Rules;
import minotaur.gen.MazeGenerator;
import org.junit.jupiter.api.Test;

class HeuristicTest {

    @Test
    void manhattanNeverExceedsWallDistance() {
        for (long seed = 0; seed < 50; seed++) {
            Puzzle p = MazeGenerator.generate(7, 5, 0.1, seed);
            var man = new Manhattan().prepare(p);
            var wall = new WallDistance().prepare(p);
            for (int t = 0; t < p.maze().n(); t++) {
                assertTrue(man.estimate(t, 0) <= wall.estimate(t, 0));
            }
        }
    }

    @Test
    void wallDistanceIsConsistent() {
        for (long seed = 0; seed < 50; seed++) {
            Puzzle p = MazeGenerator.generate(7, 5, 0.1, seed);
            var wall = new WallDistance().prepare(p);
            for (int t = 0; t < p.maze().n(); t++) {
                for (int dir = 0; dir < Rules.S; dir++) {
                    if (p.maze().open(t, dir)) {
                        assertTrue(Math.abs(wall.estimate(t, 0) - wall.estimate(p.maze().move(t, dir), 0)) <= 1);
                    }
                }
            }
        }
    }

    /** 출구 칸에서는 나가는 한 수만 남는다. */
    @Test
    void exitCellIsOneMoveAway() {
        Puzzle p = MazeGenerator.generate(7, 5, 0.1, 1);
        assertEquals(1, new Manhattan().prepare(p).estimate(p.exit(), 0));
        assertEquals(1, new WallDistance().prepare(p).estimate(p.exit(), 0));
        assertEquals(0, new Zero().prepare(p).estimate(p.exit(), 0));
    }

    @Test
    void setupCountsVisitedCells() {
        Puzzle p = MazeGenerator.generate(7, 5, 0.1, 1);
        assertEquals(0, new Zero().prepare(p).setup());
        assertEquals(0, new Manhattan().prepare(p).setup());
        assertEquals(35, new WallDistance().prepare(p).setup());
    }

    @Test
    void unreachableCellIsNegative() {
        byte[] open = {1 << Rules.R, 1 << Rules.L, 1 << Rules.R, 1 << Rules.L}; // 0-1 | 2-3
        var wall = new WallDistance().prepare(new Puzzle(new Maze(4, 1, open), 0, 3, 3, Rules.R));
        assertTrue(wall.estimate(0, 3) < 0);
        assertEquals(2, wall.estimate(2, 0));
        assertEquals(2, wall.setup());
    }
}
