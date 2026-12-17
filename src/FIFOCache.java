import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;

/**
 * Single-threaded FIFO cache, the baseline for LRUCache: evicts the entry inserted
 * earliest. Reads and updates do not change the eviction order.
 */
public final class FIFOCache implements Cache {
    private final int capacity;
    private final Map<Integer, Integer> entries = new HashMap<>();
    private final Queue<Integer> insertionOrder = new ArrayDeque<>();

    public FIFOCache(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be greater than zero");
        }
        this.capacity = capacity;
    }

    /** Returns the value, or -1 if absent. Unlike LRU, a hit does not protect the entry. */
    @Override
    public int get(int key) {
        validateKey(key);
        Integer value = entries.get(key);
        return value == null ? -1 : value;
    }

    /** Adds or updates an entry. Unlike LRU, an update keeps the original position. */
    @Override
    public void put(int key, int value) {
        validateKey(key);
        if (entries.containsKey(key)) {
            entries.put(key, value);
            return;
        }
        if (entries.size() == capacity) {
            entries.remove(insertionOrder.remove());
        }
        entries.put(key, value);
        insertionOrder.add(key);
    }

    @Override
    public int size() {
        return entries.size();
    }

    private static void validateKey(int key) {
        if (key < 0) {
            throw new IllegalArgumentException("Key must be non-negative");
        }
    }
}
