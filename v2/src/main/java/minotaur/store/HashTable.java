package minotaur.store;

/** 도달한 상태만 담는 개방 주소법 해시. 박싱이 결과를 가리지 않게 직접 구현한다. */
public final class HashTable implements StateTable {

    private int[] keyPlusOne = new int[1024];
    private int[] value = new int[1024];
    private int size;

    /** 표의 크기는 {@code states}와 무관하다. {@link DenseTable}과 생성자 모양을 맞춘 것이다. */
    public HashTable(int states) {}

    @Override
    public int get(int state) {
        int i = slot(state);
        return keyPlusOne[i] == 0 ? -1 : value[i];
    }

    @Override
    public void put(int state, int node) {
        int i = slot(state);
        if (keyPlusOne[i] == 0) {
            keyPlusOne[i] = state + 1;
            size++;
        }
        value[i] = node;
        if (size * 2 > keyPlusOne.length) grow();
    }

    private int slot(int state) {
        int mask = keyPlusOne.length - 1;
        int h = state * 0x9E3779B9;
        int i = (h ^ h >>> 15) & mask;
        while (keyPlusOne[i] != 0 && keyPlusOne[i] != state + 1) i = i + 1 & mask;
        return i;
    }

    private void grow() {
        int[] oldKeys = keyPlusOne, oldValues = value;
        keyPlusOne = new int[oldKeys.length * 2];
        value = new int[oldKeys.length * 2];
        for (int i = 0; i < oldKeys.length; i++) {
            if (oldKeys[i] == 0) continue;
            int j = slot(oldKeys[i] - 1);
            keyPlusOne[j] = oldKeys[i];
            value[j] = oldValues[i];
        }
    }
}
