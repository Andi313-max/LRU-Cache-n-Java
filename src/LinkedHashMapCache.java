import java.util.LinkedHashMap;
import java.util.Map;

/** Single-threaded LRU cache built on the JDK's access-ordered LinkedHashMap. */
public final class LinkedHashMapCache implements Cache {
    private final Map<Integer, Integer> entries;

    public LinkedHashMapCache(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be greater than zero");
        }
        // The third argument selects access order instead of insertion order.
        entries = new LinkedHashMap<Integer, Integer>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<Integer, Integer> eldest) {
                return size() > capacity;
            }
        };
    }

    @Override
    public int get(int key) {
        validateKey(key);
        Integer value = entries.get(key);
        return value == null ? -1 : value;
    }

    @Override
    public void put(int key, int value) {
        validateKey(key);
        entries.put(key, value);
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
