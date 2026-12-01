package minotaur.solver;

import minotaur.core.Puzzle;

/** 탐색 알고리즘 하나. 설정 외에는 상태를 갖지 않아 같은 인스턴스로 여러 문제를 풀어도 된다. */
public interface Solver {

    Result solve(Puzzle p);
}
