package minotaur.bench;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import minotaur.core.Puzzle;
import minotaur.gen.MazeGenerator;
import minotaur.heuristic.WallDistance;
import minotaur.solver.Bfs;
import minotaur.solver.Result;
import minotaur.solver.Solver;
import minotaur.store.HashTable;

/** 측정에 쓰는 미로의 목록. 시드 0부터 훑어 조건에 맞는 것을 앞에서부터 고른다. */
public final class Corpus {

    /**
     * hard: 미노타우로스가 우회를 강요한다. easy: 최단 거리로 나간다.
     * unsolvable: 해가 없고 도달 상태가 N개 이상이다(바로 잡히는 미로는 잴 것이 없다).
     */
    public static final List<String> GROUPS = List.of("hard", "easy", "unsolvable");
    public static final int[] SIZES = {8, 16, 32, 64};
    public static final int PER_GROUP = 10;
    private static final double BRAID = 0.1;
    private static final long SEED_CAP = 50_000;

    public record Case(String group, int size, long seed) {

        public Puzzle puzzle() {
            return MazeGenerator.generate(size, size, BRAID, seed);
        }
    }

    private Corpus() {}

    public static List<Case> build(int[] sizes, int perGroup, long seedCap) {
        Solver bfs = new Bfs(HashTable::new);
        List<Case> all = new ArrayList<>();
        for (int size : sizes) {
            Map<String, List<Case>> picked = new LinkedHashMap<>();
            for (String group : GROUPS) if (wanted(group, size)) picked.put(group, new ArrayList<>());
            for (long seed = 0; !full(picked, perGroup); seed++) {
                if (seed >= seedCap) {
                    throw new IllegalStateException(
                            size + "칸: 시드 " + seedCap + "개로 무리를 채우지 못함 " + missing(picked, perGroup));
                }
                Case c = new Case("", size, seed);
                String group = classify(c.puzzle(), bfs);
                if (picked.containsKey(group) && picked.get(group).size() < perGroup) {
                    picked.get(group).add(new Case(group, size, seed));
                }
            }
            picked.values().forEach(all::addAll);
        }
        return all;
    }

    /** 어느 무리에도 들지 않으면 null. */
    private static String classify(Puzzle p, Solver bfs) {
        Result r = bfs.solve(p);
        if (!r.solved()) return r.stats().expanded() >= p.maze().n() ? "unsolvable" : null;
        int d = new WallDistance().prepare(p).estimate(p.theseus(), p.minotaur());
        if (d < p.maze().w() / 2) return null;
        int length = r.moves().length();
        if (2 * length >= 3 * d) return "hard";
        return length == d ? "easy" : null;
    }

    /** 도달 상태가 N개 이상인 unsolvable은 64×64에서 찾지 못했다(시드 6,000개에서 최대 240개). */
    private static boolean wanted(String group, int size) {
        return !group.equals("unsolvable") || size < 64;
    }

    private static boolean full(Map<String, List<Case>> picked, int perGroup) {
        return picked.values().stream().allMatch(l -> l.size() == perGroup);
    }

    private static String missing(Map<String, List<Case>> picked, int perGroup) {
        StringBuilder s = new StringBuilder();
        picked.forEach((group, l) -> {
            if (l.size() < perGroup) s.append(group).append(' ').append(l.size()).append('/').append(perGroup).append(' ');
        });
        return s.toString().strip();
    }

    public static void write(Path file, List<Case> cases) throws IOException {
        StringBuilder s = new StringBuilder("group,size,seed\n");
        for (Case c : cases) s.append(c.group()).append(',').append(c.size()).append(',').append(c.seed()).append('\n');
        Files.writeString(file, s);
    }

    public static List<Case> read(Path file) throws IOException {
        return Files.readAllLines(file).stream().skip(1).map(line -> {
            String[] f = line.strip().split(",");
            return new Case(f[0], Integer.parseInt(f[1]), Long.parseLong(f[2]));
        }).toList();
    }

    public static void main(String[] args) throws IOException {
        List<Case> cases = build(SIZES, PER_GROUP, SEED_CAP);
        write(Path.of("corpus.csv"), cases);
        System.out.println("corpus.csv: 미로 " + cases.size() + "개");
    }
}
