package minotaur.heuristic;

import minotaur.core.Puzzle;

/** 남은 수의 하한. 퍼즐마다 한 번 준비하고 상태마다 값을 묻는다. */
public interface Heuristic {

    Prepared prepare(Puzzle p);

    interface Prepared {

        /** 출구로 나가는 수까지 포함한 하한. 출구에 닿을 수 없으면 음수. */
        int estimate(int t, int m);

        /** 준비하면서 방문한 칸 수. */
        default int setup() {
            return 0;
        }
    }
}
