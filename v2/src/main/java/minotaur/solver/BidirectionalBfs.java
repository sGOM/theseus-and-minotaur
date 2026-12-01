package minotaur.solver;

import java.util.function.IntFunction;
import minotaur.core.Maze;
import minotaur.core.Puzzle;
import minotaur.core.Rules;
import minotaur.store.NodeStore;
import minotaur.store.StateTable;

/**
 * 시작에서 앞으로, 출구에서 뒤로 층을 번갈아 펼쳐 만나면 끝낸다.
 * 목표가 상태 하나가 아니라 "테세우스가 출구 칸에 있는 모든 상태"라서 뒤쪽은 N-1개에서 시작한다.
 */
public final class BidirectionalBfs implements Solver {

    private final IntFunction<StateTable> tables;
    private final boolean alternate;

    /**
     * @param alternate 참이면 앞뒤를 번갈아, 거짓이면 작은 층(같으면 앞쪽)을 펼친다. 거짓일 때는
     *                  뒤쪽 시작 층이 N-1개라 거의 항상 앞쪽만 펼쳐 순방향 탐색과 같아진다.
     */
    public BidirectionalBfs(IntFunction<StateTable> tables, boolean alternate) {
        this.tables = tables;
        this.alternate = alternate;
    }

    @Override
    public Result solve(Puzzle p) {
        Search s = new Search(p);
        long expanded = 0, peakOpen = s.forward.size() + s.backward.size();
        if (p.theseus() == p.exit()) {
            return new Result(s.forward.nodes.path(0, p), s.stats(0, peakOpen));
        }
        for (int turn = 0; s.forward.size() > 0 && s.backward.size() > 0; turn++) {
            boolean ahead = alternate ? turn % 2 == 0 : s.forward.size() <= s.backward.size();
            Side side = ahead ? s.forward : s.backward;
            Side other = ahead ? s.backward : s.forward;
            expanded += side.size();
            int end = side.end;
            for (int node = side.begin; node < end; node++) {
                if (ahead) s.expandForward(node);
                else s.expandBackward(node);
            }
            side.begin = end;
            side.end = side.nodes.size();
            peakOpen = Math.max(peakOpen, s.forward.size() + s.backward.size());
            for (int node = side.begin; node < side.end; node++) {
                int meeting = other.table.get(side.nodes.state(node));
                if (meeting < 0) continue;
                String moves = ahead ? s.join(node, meeting) : s.join(meeting, node);
                return new Result(moves, s.stats(expanded, peakOpen));
            }
        }
        return new Result(null, s.stats(expanded, peakOpen));
    }

    /** 한 방향. 노드 번호가 들어간 순서이므로 현재 층은 [begin, end)다. */
    private static final class Side {
        final StateTable table;
        final NodeStore nodes = new NodeStore();
        int begin;
        int end;

        Side(StateTable table) {
            this.table = table;
        }

        void add(int state, int parent, int g) {
            if (table.get(state) < 0) table.put(state, nodes.add(state, parent, g));
        }

        int size() {
            return end - begin;
        }
    }

    private final class Search {
        final Puzzle p;
        final Maze maze;
        final int n;
        final Side forward;
        final Side backward;
        final int[] sources = new int[13];

        Search(Puzzle p) {
            this.p = p;
            maze = p.maze();
            n = maze.n();
            forward = new Side(tables.apply(n * n));
            backward = new Side(tables.apply(n * n));
            forward.add(p.minotaur() * n + p.theseus(), -1, 0);
            for (int m = 0; m < n; m++) {
                if (m != p.exit()) backward.add(m * n + p.exit(), -1, 0);
            }
            forward.end = forward.nodes.size();
            backward.end = backward.nodes.size();
        }

        void expandForward(int node) {
            int t = forward.nodes.state(node) % n, m = forward.nodes.state(node) / n;
            for (int dir = 0; dir <= Rules.S; dir++) {
                if (!maze.open(t, dir)) continue;
                int t2 = maze.move(t, dir);
                int m2 = Rules.nextMinotaur(maze, m, t2);
                if (m2 != t2) forward.add(m2 * n + t2, node, forward.nodes.g(node) + 1);
            }
        }

        void expandBackward(int node) {
            int t = backward.nodes.state(node) % n, m = backward.nodes.state(node) / n;
            int count = Rules.minotaurSources(maze, m, t, sources);
            for (int i = 0; i < count; i++) {
                for (int dir = 0; dir <= Rules.S; dir++) {
                    if (!maze.open(t, dir)) continue;
                    int t0 = maze.move(t, dir);
                    if (t0 != sources[i]) {
                        backward.add(sources[i] * n + t0, node, backward.nodes.g(node) + 1);
                    }
                }
            }
        }

        /** 앞쪽 조각 + 뒤쪽 조각. 뒤쪽 노드의 부모는 출구에 한 턴 더 가까운 상태다. */
        String join(int f, int b) {
            String head = forward.nodes.path(f, p);
            StringBuilder moves = new StringBuilder(head.substring(0, head.length() - 1));
            NodeStore nodes = backward.nodes;
            for (int c = b; nodes.parent(c) >= 0; c = nodes.parent(c)) {
                int dir = Rules.dirBetween(maze, nodes.state(c) % n, nodes.state(nodes.parent(c)) % n);
                moves.append(Rules.NAMES.charAt(dir));
            }
            return moves.append(Rules.NAMES.charAt(p.exitDir())).toString();
        }

        Stats stats(long expanded, long peakOpen) {
            return new Stats(expanded, forward.nodes.size() + backward.nodes.size(), peakOpen, 0);
        }
    }
}
