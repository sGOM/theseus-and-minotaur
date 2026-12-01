package minotaur.queue;

import java.util.Arrays;

/** 우선순위마다 스택 하나. 우선순위가 작은 정수라서 넣고 빼기가 O(1)이다. */
public final class BucketQueue implements OpenQueue {

    private int[][] bucket = new int[64][];
    private int[] count = new int[64];
    private int min;
    private int size;

    @Override
    public void add(int priority, int item) {
        if (priority >= bucket.length) {
            int length = Math.max(priority + 1, bucket.length * 2);
            bucket = Arrays.copyOf(bucket, length);
            count = Arrays.copyOf(count, length);
        }
        int[] b = bucket[priority];
        if (b == null) {
            b = bucket[priority] = new int[16];
        } else if (count[priority] == b.length) {
            b = bucket[priority] = Arrays.copyOf(b, b.length * 2);
        }
        b[count[priority]++] = item;
        if (size++ == 0 || priority < min) min = priority;
    }

    @Override
    public int poll() {
        while (count[min] == 0) min++;
        size--;
        return bucket[min][--count[min]];
    }

    @Override
    public int size() {
        return size;
    }
}
