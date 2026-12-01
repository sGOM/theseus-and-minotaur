package minotaur.heuristic;

import minotaur.core.Puzzle;

/** 벽과 미노타우로스를 무시한 거리. */
public final class Manhattan implements Heuristic {

    @Override
    public Prepared prepare(Puzzle p) {
        int w = p.maze().w();
        int ex = p.exit() % w, ey = p.exit() / w;
        return (t, m) -> Math.abs(t % w - ex) + Math.abs(t / w - ey) + 1;
    }
}
