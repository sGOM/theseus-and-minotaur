package minotaur.solver;

import java.util.Arrays;
import minotaur.core.Maze;
import minotaur.core.Puzzle;
import minotaur.core.Rules;

/**
 * 미노타우로스의 칸마다 테세우스 칸의 집합을 비트셋으로 두고 한 층을 통째로 옮기는 너비 우선 탐색.
 * 미노타우로스의 다음 칸은 많아야 13가지라서, 칸별 마스크와 AND하면 전이가 끝난다.
 * 마스크를 만드는 비용이 크므로 처음 만나는 칸에서만 만들고 setup에 센다.
 */
public final class BitParallelBfs implements Solver {

    @Override
    public Result solve(Puzzle p) {
        return new Search(p).run();
    }

    private static final class Search {
        final Puzzle p;
        final Maze maze;
        final int n;
        final int words;
        final long[][] passage = new long[Rules.S][]; // 방향마다 그쪽으로 열린 칸

        final long[][] visited; // m → 테세우스 칸의 집합
        long[][] layer;
        long[][] nextLayer;
        int[] active; // 현재 층에 상태가 있는 m
        int activeCount;
        int[] nextActive;
        int nextActiveCount;

        final int[][] target; // m → 다음 칸의 목록
        final long[][] mask; // m → 다음 칸별로 그곳으로 가게 하는 테세우스 칸의 집합

        // 경로 복원용: 새로 켠 비트의 기록. 층 g의 기록은 [layerStart[g], layerStart[g + 1])
        int[] logM = new int[256];
        int[] logWord = new int[256];
        long[] logBits = new long[256];
        int logSize;
        int[] layerStart = new int[64];

        long expanded;
        long generated;
        long peakOpen;
        long setup;

        Search(Puzzle p) {
            this.p = p;
            maze = p.maze();
            n = maze.n();
            words = (n + 63) >>> 6;
            for (int dir = 0; dir < Rules.S; dir++) {
                passage[dir] = new long[words];
                for (int c = 0; c < n; c++) {
                    if (maze.open(c, dir)) passage[dir][c >>> 6] |= 1L << c;
                }
            }
            visited = new long[n][];
            layer = new long[n][];
            nextLayer = new long[n][];
            active = new int[n];
            nextActive = new int[n];
            target = new int[n][];
            mask = new long[n][];
        }

        Result run() {
            long layerStates = turnOn(p.minotaur(), p.theseus() >>> 6, 1L << p.theseus());
            long[] spread = new long[words];
            for (int depth = 0; ; depth++) {
                advance(depth);
                if (activeCount == 0) return new Result(null, stats());
                generated += layerStates;
                peakOpen = Math.max(peakOpen, layerStates);

                int goal = goalMinotaur();
                if (goal >= 0) return new Result(path(depth, goal), stats());

                expanded += layerStates;
                layerStates = 0;
                for (int i = 0; i < activeCount; i++) {
                    int m = active[i];
                    moveTheseus(layer[m], spread);
                    layer[m] = null;
                    if (target[m] == null) buildMasks(m);
                    for (int j = 0; j < target[m].length; j++) {
                        for (int z = 0; z < words; z++) {
                            long bits = spread[z] & mask[m][j * words + z];
                            if (bits != 0) layerStates += turnOn(target[m][j], z, bits);
                        }
                    }
                }
            }
        }

        /** 다음 층에 상태를 켠다. 이미 본 것은 빼고, 새로 켠 개수를 돌려준다. */
        int turnOn(int m, int word, long bits) {
            if (visited[m] == null) visited[m] = new long[words];
            long fresh = bits & ~visited[m][word];
            if (fresh == 0) return 0;
            visited[m][word] |= fresh;
            if (nextLayer[m] == null) {
                nextLayer[m] = new long[words];
                nextActive[nextActiveCount++] = m;
            }
            nextLayer[m][word] |= fresh;
            log(m, word, fresh);
            return Long.bitCount(fresh);
        }

        /** 다음 층을 현재 층으로 삼는다. */
        void advance(int depth) {
            long[][] l = layer;
            layer = nextLayer;
            nextLayer = l;
            int[] a = active;
            active = nextActive;
            nextActive = a;
            activeCount = nextActiveCount;
            nextActiveCount = 0;
            if (depth + 1 >= layerStart.length) layerStart = Arrays.copyOf(layerStart, layerStart.length * 2);
            layerStart[depth + 1] = logSize;
        }

        int goalMinotaur() {
            int best = -1;
            for (int i = 0; i < activeCount; i++) {
                int m = active[i];
                if ((layer[m][p.exit() >>> 6] >>> p.exit() & 1) != 0 && (best < 0 || m < best)) best = m;
            }
            return best;
        }

        /** 집합의 모든 칸을 네 방향과 대기로 옮긴 합집합. */
        void moveTheseus(long[] from, long[] to) {
            System.arraycopy(from, 0, to, 0, words);
            shiftUp(from, passage[Rules.R], 1, to);
            shiftDown(from, passage[Rules.L], 1, to);
            shiftUp(from, passage[Rules.D], maze.w(), to);
            shiftDown(from, passage[Rules.U], maze.w(), to);
        }

        /** {@code to |= (from & filter) << k}. 자바의 {@code >>> 64}는 {@code >>> 0}이라 r이 0이면 이월하지 않는다. */
        void shiftUp(long[] from, long[] filter, int k, long[] to) {
            int q = k >>> 6, r = k & 63;
            for (int z = q; z < words; z++) {
                to[z] |= (from[z - q] & filter[z - q]) << r;
                if (r > 0 && z > q) to[z] |= (from[z - q - 1] & filter[z - q - 1]) >>> 64 - r;
            }
        }

        /** {@code to |= (from & filter) >>> k}. */
        void shiftDown(long[] from, long[] filter, int k, long[] to) {
            int q = k >>> 6, r = k & 63;
            for (int z = 0; z + q < words; z++) {
                to[z] |= (from[z + q] & filter[z + q]) >>> r;
                if (r > 0 && z + q + 1 < words) to[z] |= (from[z + q + 1] & filter[z + q + 1]) << 64 - r;
            }
        }

        void buildMasks(int m) {
            setup += n;
            int[] targets = new int[13];
            long[] masks = new long[13 * words];
            int count = 0;
            for (int t = 0; t < n; t++) {
                int to = Rules.nextMinotaur(maze, m, t);
                if (to == t) continue; // 잡힌다
                int j = 0;
                while (j < count && targets[j] != to) j++;
                if (j == count) targets[count++] = to;
                masks[j * words + (t >>> 6)] |= 1L << t;
            }
            target[m] = Arrays.copyOf(targets, count);
            mask[m] = Arrays.copyOf(masks, count * words);
        }

        void log(int m, int word, long bits) {
            if (logSize == logM.length) {
                logM = Arrays.copyOf(logM, logSize * 2);
                logWord = Arrays.copyOf(logWord, logSize * 2);
                logBits = Arrays.copyOf(logBits, logSize * 2);
            }
            logM[logSize] = m;
            logWord[logSize] = word;
            logBits[logSize++] = bits;
        }

        /** 목표 층에서 시작해 앞 층의 기록에서 선행 상태를 하나씩 찾는다. */
        String path(int depth, int goal) {
            char[] moves = new char[depth + 1];
            moves[depth] = Rules.NAMES.charAt(p.exitDir());
            int t = p.exit(), m = goal;
            for (int g = depth - 1; g >= 0; g--) {
                int dir = -1;
                for (int e = layerStart[g]; e < layerStart[g + 1] && dir < 0; e++) {
                    dir = moveFrom(e, t, m);
                    if (dir >= 0) {
                        moves[g] = Rules.NAMES.charAt(dir);
                        t = maze.move(t, dir == Rules.S ? dir : dir ^ 1);
                        m = logM[e];
                    }
                }
            }
            return new String(moves);
        }

        /** 기록 {@code e}의 상태에서 한 턴에 (t, m)이 되는 테세우스의 수. 없으면 -1. */
        int moveFrom(int e, int t, int m) {
            for (int dir = 0; dir <= Rules.S; dir++) {
                int back = dir == Rules.S ? dir : dir ^ 1;
                if (!maze.open(t, back)) continue;
                int from = maze.move(t, back);
                if (logWord[e] == from >>> 6 && (logBits[e] >>> from & 1) != 0
                        && Rules.nextMinotaur(maze, logM[e], t) == m) {
                    return dir;
                }
            }
            return -1;
        }

        Stats stats() {
            return new Stats(expanded, generated, peakOpen, setup);
        }
    }
}
