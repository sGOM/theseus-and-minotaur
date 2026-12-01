package minotaur.heuristic;

import java.util.Arrays;
import minotaur.core.Maze;
import minotaur.core.Puzzle;
import minotaur.core.Rules;

/** 미노타우로스만 무시한 거리. 출구에서 벽을 따라 너비 우선으로 잰다. */
public final class WallDistance implements Heuristic {

    @Override
    public Prepared prepare(Puzzle p) {
        Maze maze = p.maze();
        int[] distance = new int[maze.n()];
        Arrays.fill(distance, -1);
        int[] queue = new int[maze.n()];
        int head = 0, tail = 0;
        distance[p.exit()] = 1;
        queue[tail++] = p.exit();
        while (head < tail) {
            int c = queue[head++];
            for (int dir = 0; dir < Rules.S; dir++) {
                if (!maze.open(c, dir)) continue;
                int next = maze.move(c, dir);
                if (distance[next] >= 0) continue;
                distance[next] = distance[c] + 1;
                queue[tail++] = next;
            }
        }
        int visited = tail;
        return new Prepared() {
            @Override
            public int estimate(int t, int m) {
                return distance[t];
            }

            @Override
            public int setup() {
                return visited;
            }
        };
    }
}
