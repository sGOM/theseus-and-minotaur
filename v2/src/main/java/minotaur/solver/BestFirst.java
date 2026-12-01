package minotaur.solver;

import java.util.BitSet;
import java.util.function.IntFunction;
import java.util.function.Supplier;
import minotaur.core.Maze;
import minotaur.core.Puzzle;
import minotaur.core.Rules;
import minotaur.heuristic.Heuristic;
import minotaur.queue.OpenQueue;
import minotaur.store.NodeStore;
import minotaur.store.StateTable;

/**
 * 우선순위 {@code gWeight * g + hWeight * h}가 작은 것부터 펼친다.
 * (1,0) Dijkstra, (1,1) A*, (1,w) Weighted A*, (0,1) Greedy.
 * g는 여기서 더하므로 휴리스틱이 빠뜨릴 수 없다. 닫힌 상태는 다시 열지 않는다.
 */
public final class BestFirst implements Solver {

    private final int gWeight;
    private final int hWeight;
    private final Heuristic heuristic;
    private final IntFunction<StateTable> tables;
    private final Supplier<OpenQueue> queues;

    public BestFirst(int gWeight, int hWeight, Heuristic heuristic,
                     IntFunction<StateTable> tables, Supplier<OpenQueue> queues) {
        this.gWeight = gWeight;
        this.hWeight = hWeight;
        this.heuristic = heuristic;
        this.tables = tables;
        this.queues = queues;
    }

    @Override
    public Result solve(Puzzle p) {
        Maze maze = p.maze();
        int n = maze.n();
        Heuristic.Prepared h = heuristic.prepare(p);
        StateTable table = tables.apply(n * n);
        NodeStore nodes = new NodeStore();
        BitSet closed = new BitSet();
        OpenQueue open = queues.get();
        long expanded = 0, peakOpen = 0;

        int startEstimate = h.estimate(p.theseus(), p.minotaur());
        if (startEstimate >= 0) {
            int start = p.minotaur() * n + p.theseus();
            int node = nodes.add(start, -1, 0);
            table.put(start, node);
            open.add(hWeight * startEstimate, node);
            peakOpen = 1;
        }
        while (!open.isEmpty()) {
            int node = open.poll();
            if (closed.get(node)) continue; // 더 짧은 경로로 이미 펼친 낡은 항목
            int t = nodes.state(node) % n, m = nodes.state(node) / n;
            if (t == p.exit()) {
                return new Result(nodes.path(node, p), new Stats(expanded, nodes.size(), peakOpen, h.setup()));
            }
            closed.set(node);
            expanded++;
            int g = nodes.g(node) + 1;
            for (int dir = 0; dir <= Rules.S; dir++) {
                if (!maze.open(t, dir)) continue;
                int t2 = maze.move(t, dir);
                int m2 = Rules.nextMinotaur(maze, m, t2);
                if (m2 == t2) continue;
                int state = m2 * n + t2;
                int known = table.get(state);
                if (known >= 0 && (closed.get(known) || nodes.g(known) <= g)) continue;
                int estimate = h.estimate(t2, m2);
                if (estimate < 0) continue;
                if (known < 0) {
                    known = nodes.add(state, node, g);
                    table.put(state, known);
                } else {
                    nodes.update(known, node, g);
                }
                open.add(gWeight * g + hWeight * estimate, known);
            }
            peakOpen = Math.max(peakOpen, open.size());
        }
        return new Result(null, new Stats(expanded, nodes.size(), peakOpen, h.setup()));
    }
}
