package minotaur.queue;

import java.util.Arrays;

/** 이진 힙. PriorityQueue의 박싱이 큐의 비교를 가리지 않게 직접 구현한다. */
public final class HeapQueue implements OpenQueue {

    private long[] key = new long[256];
    private int[] item = new int[256];
    private int size;
    private int seq;

    @Override
    public void add(int priority, int value) {
        if (size == key.length) {
            key = Arrays.copyOf(key, size * 2);
            item = Arrays.copyOf(item, size * 2);
        }
        long k = (long) priority << 32 | (Integer.MAX_VALUE - seq++); // 동점이면 나중 것이 작다
        int i = size++;
        while (i > 0) {
            int up = (i - 1) >>> 1;
            if (key[up] <= k) break;
            key[i] = key[up];
            item[i] = item[up];
            i = up;
        }
        key[i] = k;
        item[i] = value;
    }

    @Override
    public int poll() {
        int top = item[0];
        long k = key[--size];
        int value = item[size];
        int i = 0;
        while (true) {
            int child = 2 * i + 1;
            if (child >= size) break;
            if (child + 1 < size && key[child + 1] < key[child]) child++;
            if (key[child] >= k) break;
            key[i] = key[child];
            item[i] = item[child];
            i = child;
        }
        key[i] = k;
        item[i] = value;
        return top;
    }

    @Override
    public int size() {
        return size;
    }
}
