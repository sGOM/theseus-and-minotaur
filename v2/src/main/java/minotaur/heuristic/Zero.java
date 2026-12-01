package minotaur.heuristic;

import minotaur.core.Puzzle;

/** 아무것도 모른다. A*가 Dijkstra가 된다. */
public final class Zero implements Heuristic {

    @Override
    public Prepared prepare(Puzzle p) {
        return (t, m) -> 0;
    }
}
