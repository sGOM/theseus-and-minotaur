package minotaur.store;

import java.util.Arrays;
import minotaur.core.Puzzle;
import minotaur.core.Rules;

/** 탐색 노드의 상태, 부모, g. 노드 번호는 추가한 순서다. */
public final class NodeStore {

    private int[] state = new int[256];
    private int[] parent = new int[256];
    private int[] g = new int[256];
    private int size;

    public int add(int state, int parent, int g) {
        if (size == this.state.length) {
            this.state = Arrays.copyOf(this.state, size * 2);
            this.parent = Arrays.copyOf(this.parent, size * 2);
            this.g = Arrays.copyOf(this.g, size * 2);
        }
        this.state[size] = state;
        this.parent[size] = parent;
        this.g[size] = g;
        return size++;
    }

    public void update(int i, int parent, int g) {
        this.parent[i] = parent;
        this.g[i] = g;
    }

    public int state(int i) {
        return state[i];
    }

    public int parent(int i) {
        return parent[i];
    }

    public int g(int i) {
        return g[i];
    }

    public int size() {
        return size;
    }

    /** 시작 노드(부모 -1)에서 {@code node}까지 움직인 뒤 출구로 나가는 수열. */
    public String path(int node, Puzzle p) {
        int n = p.maze().n();
        char[] moves = new char[g[node] + 1];
        int i = moves.length;
        moves[--i] = Rules.NAMES.charAt(p.exitDir());
        for (int c = node; parent[c] >= 0; c = parent[c]) {
            int dir = Rules.dirBetween(p.maze(), state[parent[c]] % n, state[c] % n);
            moves[--i] = Rules.NAMES.charAt(dir);
        }
        return new String(moves);
    }
}
