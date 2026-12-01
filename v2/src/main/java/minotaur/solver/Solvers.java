package minotaur.solver;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import minotaur.store.DenseTable;
import minotaur.store.HashTable;

/** 등록부. 테스트와 벤치마크가 이 목록을 순회하므로 새 알고리즘은 여기에 한 줄만 더하면 된다. */
public final class Solvers {

    /** @param bound 최단 수의 몇 배 이내를 보장하는가. 최적이면 1, 보장이 없으면 무한대 */
    public record Entry(String name, Supplier<Solver> factory, double bound) {

        @Override
        public String toString() {
            return name;
        }
    }

    public static final List<Entry> ALL = List.of(
            optimal("bfs-hash", () -> new Bfs(HashTable::new)),
            optimal("bfs-dense", () -> new Bfs(DenseTable::new)));

    private Solvers() {}

    private static Entry optimal(String name, Supplier<Solver> factory) {
        return new Entry(name, factory, 1);
    }

    /** 쉼표로 나열한 이름의 솔버. 비어 있거나 null이면 전체. */
    public static List<Entry> select(String names) {
        if (names == null || names.isBlank()) return ALL;
        return Arrays.stream(names.split(",")).map(String::strip).map(Solvers::named).toList();
    }

    private static Entry named(String name) {
        return ALL.stream().filter(e -> e.name().equals(name)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "없는 솔버: " + name + ". 쓸 수 있는 이름: " + ALL));
    }
}
