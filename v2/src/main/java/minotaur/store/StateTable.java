package minotaur.store;

/** 상태 번호 → 노드 번호. 표현 방식의 비용을 비교하려고 구현을 바꿔 끼운다. */
public interface StateTable {

    /** 없으면 -1. */
    int get(int state);

    void put(int state, int node);
}
