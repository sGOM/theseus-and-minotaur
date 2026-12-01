package minotaur.core;

/** 모든 솔버가 공유하는 규칙. 이웃은 항상 R, L, D, U, 대기 순으로 펼친다. */
public final class Rules {

    public static final int R = 0, L = 1, D = 2, U = 3, S = 4;
    public static final String NAMES = "RLDUS";

    private Rules() {}

    /** 테세우스가 {@code t}에 있을 때 미노타우로스가 두 번 움직인 뒤의 칸. */
    public static int nextMinotaur(Maze maze, int m, int t) {
        return step(maze, step(maze, m, t), t);
    }

    private static int step(Maze maze, int m, int t) {
        int w = maze.w();
        int dx = t % w - m % w;
        if (dx > 0 && maze.open(m, R)) return maze.move(m, R);
        if (dx < 0 && maze.open(m, L)) return maze.move(m, L);
        int dy = t / w - m / w;
        if (dy > 0 && maze.open(m, D)) return maze.move(m, D);
        if (dy < 0 && maze.open(m, U)) return maze.move(m, U);
        return m;
    }

    /**
     * 테세우스가 {@code t}로 온 턴에 움직여 {@code m}에 도착하는 미노타우로스의 출발 칸들을 {@code out}에 담고
     * 개수를 돌려준다. 두 번 움직이므로 맨해튼 거리 2 이내만 보면 된다(최대 13칸).
     */
    public static int minotaurSources(Maze maze, int m, int t, int[] out) {
        int w = maze.w(), x = m % w, y = m / w, count = 0;
        for (int dy = -2; dy <= 2; dy++) {
            int y0 = y + dy;
            if (y0 < 0 || y0 >= maze.h()) continue;
            int reach = 2 - Math.abs(dy);
            for (int x0 = Math.max(0, x - reach); x0 <= Math.min(w - 1, x + reach); x0++) {
                int from = y0 * w + x0;
                if (nextMinotaur(maze, from, t) == m) out[count++] = from;
            }
        }
        return count;
    }

    /** 이 수열이 정말 탈출로 끝나는가. 탈출한 뒤에 남는 수가 있으면 거짓이다. */
    public static boolean replay(Puzzle p, String moves) {
        Maze maze = p.maze();
        int t = p.theseus(), m = p.minotaur();
        for (int i = 0; i < moves.length(); i++) {
            int dir = NAMES.indexOf(moves.charAt(i));
            if (dir < 0) return false;
            if (t == p.exit() && dir == p.exitDir()) return i == moves.length() - 1;
            if (!maze.open(t, dir)) return false;
            t = maze.move(t, dir);
            m = nextMinotaur(maze, m, t);
            if (m == t) return false;
        }
        return false;
    }

    /** 이웃한 두 칸 사이의 방향. 폭이 1이면 칸 번호 차이만으로는 R과 D를 구분할 수 없어 x를 먼저 본다. */
    public static int dirBetween(Maze maze, int from, int to) {
        int w = maze.w();
        int dx = to % w - from % w, dy = to / w - from / w;
        if (dx != 0) return dx > 0 ? R : L;
        if (dy != 0) return dy > 0 ? D : U;
        return S;
    }
}
