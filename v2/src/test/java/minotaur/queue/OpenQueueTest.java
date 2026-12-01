package minotaur.queue;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class OpenQueueTest {

    static Stream<Arguments> queues() {
        return Stream.of(
                Arguments.of("heap", (Supplier<OpenQueue>) HeapQueue::new),
                Arguments.of("bucket", (Supplier<OpenQueue>) BucketQueue::new));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("queues")
    void smallestFirstThenLatest(String name, Supplier<OpenQueue> make) {
        OpenQueue q = make.get();
        q.add(5, 'a');
        q.add(3, 'b');
        q.add(5, 'c');
        q.add(3, 'd');
        assertEquals(4, q.size());
        assertEquals("dbca", drain(q));
        assertTrue(q.isEmpty());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("queues")
    void smallerPriorityAddedLaterComesFirst(String name, Supplier<OpenQueue> make) {
        OpenQueue q = make.get();
        q.add(9, 'x');
        q.add(8, 'y');
        assertEquals('y', q.poll());
        q.add(2, 'z'); // 최솟값 포인터가 지나간 뒤에 더 작은 값이 온다
        assertEquals("zx", drain(q));
    }

    /** 두 큐의 순서가 완전히 같아야 시간 차이가 큐만의 비용이 된다. */
    @Test
    void heapAndBucketPopInSameOrder() {
        OpenQueue heap = new HeapQueue(), bucket = new BucketQueue();
        Random r = new Random(7);
        for (int i = 0; i < 20_000; i++) {
            if (heap.isEmpty() || r.nextInt(5) < 3) {
                int priority = r.nextInt(60);
                heap.add(priority, i);
                bucket.add(priority, i);
            } else {
                assertEquals(heap.poll(), bucket.poll());
            }
            assertEquals(heap.size(), bucket.size());
        }
        while (!heap.isEmpty()) assertEquals(heap.poll(), bucket.poll());
        assertTrue(bucket.isEmpty());
    }

    private static String drain(OpenQueue q) {
        StringBuilder s = new StringBuilder();
        while (!q.isEmpty()) s.append((char) q.poll());
        return s.toString();
    }
}
