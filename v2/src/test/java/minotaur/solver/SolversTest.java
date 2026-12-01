package minotaur.solver;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class SolversTest {

    @Test
    void selectUnknownListsNames() {
        var ex = assertThrows(IllegalArgumentException.class, () -> Solvers.select("bfs-hash,nope"));
        assertTrue(ex.getMessage().contains("nope"));
        for (var e : Solvers.ALL) assertTrue(ex.getMessage().contains(e.name()));
    }

    @Test
    void selectEmptyIsAll() {
        assertEquals(Solvers.ALL, Solvers.select(""));
        assertEquals(Solvers.ALL, Solvers.select(null));
    }

    @Test
    void selectKeepsOrderAndTrims() {
        assertEquals(List.of("bfs-dense", "bfs-hash"),
                Solvers.select(" bfs-dense , bfs-hash").stream().map(Solvers.Entry::name).toList());
    }

    /** 빈 이름이 조용히 빈 결과가 되지 않는다. */
    @Test
    void selectRejectsBlankNames() {
        assertThrows(IllegalArgumentException.class, () -> Solvers.select(","));
        assertThrows(IllegalArgumentException.class, () -> Solvers.select("bfs-hash,"));
    }

    @Test
    void namesUnique() {
        assertEquals(Solvers.ALL.size(), Solvers.ALL.stream().map(Solvers.Entry::name).distinct().count());
    }
}
