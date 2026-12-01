package minotaur.gen;

import java.util.Random;
import minotaur.core.Maze;
import minotaur.core.Puzzle;
import minotaur.core.Rules;

/**
 * 시드로 고정된 미로 생성기. 깊이 우선 완전 미로를 만든 뒤 남은 벽을 확률로 허문다.
 * 난수를 쓰는 순서가 결과를 정한다. 바꾸면 corpus.csv의 모든 미로가 달라진다.
 */
public final class MazeGenerator {

    private MazeGenerator() {}

    public static Puzzle generate(int w, int h, double braid, long seed) {
        int n = w * h;
        if (w < 1 || h < 1 || n < 2) {
            throw new IllegalArgumentException("칸이 둘 이상이어야 함: " + w + "x" + h);
        }
        Random r = new Random(seed); // java.util.Random은 알고리즘이 명세로 고정되어 있다
        Maze grid = new Maze(w, h, new byte[n]); // 경계 판정과 이동에만 쓴다
        byte[] open = new byte[n];

        carve(grid, open, r);
        for (int c = 0; c < n; c++) {
            for (int dir : new int[]{Rules.R, Rules.D}) {
                if (grid.inside(c, dir) && (open[c] >> dir & 1) == 0 && r.nextDouble() < braid) {
                    dig(grid, open, c, dir);
                }
            }
        }

        int side = r.nextInt(4);
        int at = r.nextInt(side < 2 ? w : h);
        int exit = switch (side) {
            case 0 -> at;
            case 1 -> (h - 1) * w + at;
            case 2 -> at * w;
            default -> at * w + w - 1;
        };
        int exitDir = new int[]{Rules.U, Rules.D, Rules.L, Rules.R}[side];
        int theseus = r.nextInt(n);
        int minotaur;
        do {
            minotaur = r.nextInt(n);
        } while (minotaur == theseus);
        return new Puzzle(new Maze(w, h, open), theseus, minotaur, exit, exitDir);
    }

    private static void carve(Maze grid, byte[] open, Random r) {
        int n = grid.n();
        boolean[] visited = new boolean[n];
        int[] stack = new int[n];
        int top = 0;
        stack[top++] = r.nextInt(n);
        visited[stack[0]] = true;
        int[] dirs = new int[Rules.S];
        while (top > 0) {
            int c = stack[top - 1];
            int k = 0;
            for (int dir = 0; dir < Rules.S; dir++) {
                if (grid.inside(c, dir) && !visited[grid.move(c, dir)]) dirs[k++] = dir;
            }
            if (k == 0) {
                top--;
                continue;
            }
            int dir = dirs[r.nextInt(k)];
            dig(grid, open, c, dir);
            visited[grid.move(c, dir)] = true;
            stack[top++] = grid.move(c, dir);
        }
    }

    private static void dig(Maze grid, byte[] open, int cell, int dir) {
        open[cell] |= 1 << dir;
        open[grid.move(cell, dir)] |= 1 << (dir ^ 1);
    }
}
