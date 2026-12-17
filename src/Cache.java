/** A fixed-capacity cache with non-negative integer keys and integer values. */
public interface Cache {
    /**
     * Returns the value, or -1 if absent. A hit updates the order in LRU caches.
     * @throws IllegalArgumentException if key is negative
     */
    int get(int key);

    /**
     * Adds or updates an entry. A new entry at capacity evicts one using the cache policy.
     * @throws IllegalArgumentException if key is negative
     */
    void put(int key, int value);

    /** Returns the number of stored entries. */
    int size();
}
