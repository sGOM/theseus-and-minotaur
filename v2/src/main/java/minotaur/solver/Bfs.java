package minotaur.solver;

import java.util.function.IntFunction;
import minotaur.core.Maze;
import minotaur.core.Puzzle;
import minotaur.core.Rules;
import minotaur.store.NodeStore;
import minotaur.store.StateTable;

/** 너비 우선 탐색. 노드 번호가 들어간 순서이므로 NodeStore가 곧 큐다. */
public final class Bfs implements Solver {

    private final IntFunction<StateTable> tables;

    public Bfs(IntFunction<StateTable> tables) {
        this.tables = tables;
    }

    @Override
    public Result solve(Puzzle p) {
        Maze maze = p.maze();
        int n = maze.n();
        StateTable seen = tables.apply(n * n);
        NodeStore nodes = new NodeStore();
        int start = p.minotaur() * n + p.theseus();
        seen.put(start, nodes.add(start, -1, 0));

        long expanded = 0, peakOpen = 1;
        for (int head = 0; head < nodes.size(); head++) {
            int t = nodes.state(head) % n, m = nodes.state(head) / n;
            if (t == p.exit()) {
                return new Result(nodes.path(head, p), new Stats(expanded, nodes.size(), peakOpen, 0));
            }
            expanded++;
            for (int dir = 0; dir <= Rules.S; dir++) {
                if (!maze.open(t, dir)) continue;
                int t2 = maze.move(t, dir);
                int m2 = Rules.nextMinotaur(maze, m, t2);
                if (m2 == t2) continue;
                int next = m2 * n + t2;
                if (seen.get(next) >= 0) continue;
                seen.put(next, nodes.add(next, head, nodes.g(head) + 1));
            }
            peakOpen = Math.max(peakOpen, nodes.size() - head - 1);
        }
        return new Result(null, new Stats(expanded, nodes.size(), peakOpen, 0));
    }
}
