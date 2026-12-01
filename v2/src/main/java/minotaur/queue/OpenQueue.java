package minotaur.queue;

/** 최소 우선순위 큐. 우선순위는 0 이상이고, 같으면 나중에 들어온 것이 먼저 나온다. */
public interface OpenQueue {

    void add(int priority, int item);

    int poll();

    int size();

    default boolean isEmpty() {
        return size() == 0;
    }
}
