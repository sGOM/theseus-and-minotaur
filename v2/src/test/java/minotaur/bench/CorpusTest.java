package minotaur.bench;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import minotaur.core.Puzzle;
import minotaur.heuristic.WallDistance;
import minotaur.solver.Result;
import minotaur.solver.Solvers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CorpusTest {

    @Test
    void firstHardSeeds() {
        List<Long> seeds = Corpus.build(new int[]{8, 16, 32}, 2, 50_000).stream()
                .filter(c -> c.group().equals("hard")).map(Corpus.Case::seed).toList();
        assertEquals(List.of(6L, 19L, 11L, 20L, 64L, 70L), seeds);
    }

    /** 부족한 채로 조용히 넘어가지 않는다. */
    @Test
    void failsLoudlyWhenCapReached() {
        var ex = assertThrows(IllegalStateException.class, () -> Corpus.build(new int[]{16}, 10, 20));
        assertTrue(ex.getMessage().contains("16"), ex.getMessage());
        assertTrue(ex.getMessage().contains("hard"), ex.getMessage());
    }

    @Test
    void roundTrip(@TempDir Path dir) throws Exception {
        List<Corpus.Case> cases = List.of(new Corpus.Case("hard", 8, 6), new Corpus.Case("easy", 64, 12345));
        Path file = dir.resolve("corpus.csv");
        Corpus.write(file, cases);
        assertEquals("group,size,seed\nhard,8,6\neasy,64,12345\n", Files.readString(file));
        assertEquals(cases, Corpus.read(file));
    }

    /** git이 줄바꿈을 CRLF로 바꿔도 읽을 수 있다(Windows의 autocrlf). */
    @Test
    void readsCrlf(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("corpus.csv");
        Files.writeString(file, "group,size,seed\r\nhard,8,6\r\n");
        assertEquals(List.of(new Corpus.Case("hard", 8, 6)), Corpus.read(file));
    }

    @Test
    void committedCorpusIsComplete() throws Exception {
        List<Corpus.Case> cases = Corpus.read(Path.of("corpus.csv"));
        assertEquals(110, cases.size()); // 64×64에는 unsolvable 무리가 없다
        assertEquals(110, cases.stream().distinct().count());
        for (int size : new int[]{8, 16, 32, 64}) {
            for (String group : Corpus.GROUPS) {
                var picked = cases.stream().filter(c -> c.size() == size && c.group().equals(group)).toList();
                int expected = group.equals("unsolvable") && size == 64 ? 0 : 10;
                assertEquals(expected, picked.size(), group + " " + size);
                for (Corpus.Case c : picked) assertBelongs(c);
            }
        }
    }

    private static void assertBelongs(Corpus.Case c) {
        Puzzle p = c.puzzle();
        Result r = Solvers.select("bfs-hash").get(0).factory().get().solve(p);
        int d = new WallDistance().prepare(p).estimate(p.theseus(), p.minotaur());
        switch (c.group()) {
            case "unsolvable" -> {
                assertFalse(r.solved(), c.toString());
                assertTrue(r.stats().expanded() >= p.maze().n(), c.toString());
            }
            case "hard" -> assertTrue(d >= c.size() / 2 && 2 * r.moves().length() >= 3 * d, c.toString());
            case "easy" -> assertTrue(d >= c.size() / 2 && r.moves().length() == d, c.toString());
            default -> fail("모르는 무리: " + c);
        }
    }
}
