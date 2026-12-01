package minotaur.store;

/** 상태마다 한 칸. 조회가 가장 싸지만 도달하지 않을 상태의 자리까지 할당한다. */
public final class DenseTable implements StateTable {

    private final int[] nodePlusOne;

    public DenseTable(int states) {
        nodePlusOne = new int[states];
    }

    @Override
    public int get(int state) {
        return nodePlusOne[state] - 1;
    }

    @Override
    public void put(int state, int node) {
        nodePlusOne[state] = node + 1;
    }
}
