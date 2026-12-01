package minotaur.store;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.function.IntFunction;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class StateTableTest {

    static Stream<Arguments> tables() {
        return Stream.of(
                Arguments.of("dense", (IntFunction<StateTable>) DenseTable::new),
                Arguments.of("hash", (IntFunction<StateTable>) HashTable::new));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("tables")
    void missingIsMinusOneIncludingKeyZero(String name, IntFunction<StateTable> make) {
        StateTable t = make.apply(100);
        assertEquals(-1, t.get(0));
        assertEquals(-1, t.get(99));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("tables")
    void storesNodeZeroAndOverwrites(String name, IntFunction<StateTable> make) {
        StateTable t = make.apply(100);
        t.put(0, 0);
        t.put(7, 3);
        t.put(7, 9);
        assertEquals(0, t.get(0));
        assertEquals(9, t.get(7));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("tables")
    void matchesHashMapWhileGrowing(String name, IntFunction<StateTable> make) {
        int states = 1_000_000;
        StateTable t = make.apply(states);
        Map<Integer, Integer> expected = new HashMap<>();
        Random r = new Random(1);
        for (int i = 0; i < 10_000; i++) {
            int key = r.nextInt(states);
            t.put(key, i);
            expected.put(key, i);
        }
        expected.forEach((k, v) -> assertEquals(v, t.get(k)));
        for (int i = 0; i < 10_000; i++) {
            int key = r.nextInt(states);
            assertEquals(expected.getOrDefault(key, -1), t.get(key));
        }
    }

    /** 가장 큰 상태 번호(46340² - 1)에서도 해시가 음수 인덱스를 만들지 않는다. */
    @Test
    void hashHandlesLargestState() {
        int max = 46340 * 46340 - 1;
        StateTable t = new HashTable(max + 1);
        t.put(max, 5);
        assertEquals(5, t.get(max));
        assertEquals(-1, t.get(max - 1));
    }
}
