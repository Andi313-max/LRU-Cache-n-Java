import java.util.Arrays;

/** Dependency-free tests for the comparison caches, the workloads and the benchmark loop. */
public final class ComparisonTest {
    public static void main(String[] args) {
        allVariantsFollowTheCacheContract();
        fifoIgnoresReadsAndUpdates();
        linkedHashMapEvictsLeastRecentlyUsed();
        workloadsAreReproducibleAndInRange();
        zipfMatchesTheoreticalFrequency();
        replayCountsHits();
        lruVariantsHaveEqualHits();
        System.out.println("All 7 comparison tests passed.");
    }

    private static void allVariantsFollowTheCacheContract() {
        for (String variant : Benchmark.VARIANTS) {
            Cache cache = Benchmark.create(variant, 2);
            equal(-1, cache.get(1), variant + " missing key");
            cache.put(1, 10);
            cache.put(1, 11);
            equal(11, cache.get(1), variant + " update");
            equal(1, cache.size(), variant + " update does not grow cache");
            cache.put(2, 20);
            cache.put(3, 30);
            equal(2, cache.size(), variant + " size stays at capacity");
            equal(30, cache.get(3), variant + " newest entry");
            rejects(() -> Benchmark.create(variant, 0), variant + " zero capacity");
            rejects(() -> cache.get(-1), variant + " negative get key");
            rejects(() -> cache.put(-1, 1), variant + " negative put key");
        }
    }

    private static void fifoIgnoresReadsAndUpdates() {
        Cache cache = new FIFOCache(3);
        cache.put(1, 10);
        cache.put(2, 20);
        cache.put(3, 30);
        cache.get(1);
        cache.put(1, 11);
        cache.put(4, 40);
        equal(-1, cache.get(1), "key 1 was inserted first");
        equal(20, cache.get(2), "key 2 remains");
        cache.put(5, 50);
        equal(-1, cache.get(2), "key 2 is next in insertion order");
        equal(30, cache.get(3), "key 3 remains");
    }

    private static void linkedHashMapEvictsLeastRecentlyUsed() {
        Cache cache = new LinkedHashMapCache(3);
        cache.put(1, 10);
        cache.put(2, 20);
        cache.put(3, 30);
        cache.get(1);
        cache.put(4, 40);
        equal(-1, cache.get(2), "key 2 was least recent");
        equal(10, cache.get(1), "key 1 remains");
    }

    private static void workloadsAreReproducibleAndInRange() {
        int[] zipf = WorkloadGenerator.zipf(10000, 50, 1.0, 7);
        int[] uniform = WorkloadGenerator.uniform(10000, 50, 7);
        check(Arrays.equals(zipf, WorkloadGenerator.zipf(10000, 50, 1.0, 7)), "same Zipf seed");
        check(Arrays.equals(uniform, WorkloadGenerator.uniform(10000, 50, 7)), "same uniform seed");
        for (int[] keys : new int[][] {zipf, uniform}) {
            for (int key : keys) {
                check(key >= 0 && key < 50, "key in range");
            }
        }
        check(Arrays.equals(new int[] {0, 1, 2, 0, 1}, WorkloadGenerator.scan(5, 3)), "scan order");
        rejects(() -> WorkloadGenerator.uniform(1, 0, 7), "empty key space");
        rejects(() -> WorkloadGenerator.zipf(1, 3, Double.NaN, 7), "undefined Zipf exponent");
        rejects(() -> WorkloadGenerator.zipf(1, 3, Double.POSITIVE_INFINITY, 7), "infinite Zipf exponent");
        rejects(() -> WorkloadGenerator.zipf(1, 3, -1, 7), "negative Zipf exponent");
    }

    private static void zipfMatchesTheoreticalFrequency() {
        // For keys 0, 1, 2 and exponent 1 the weights are 1, 1/2, 1/3: probabilities 6/11, 3/11, 2/11.
        int requests = 110000;
        int[] counts = new int[3];
        for (int key : WorkloadGenerator.zipf(requests, 3, 1.0, 7)) {
            counts[key]++;
        }
        int[] expected = {60000, 30000, 20000};
        for (int key = 0; key < 3; key++) {
            check(Math.abs(counts[key] - expected[key]) < 1000,
                    "Zipf frequency of key " + key + " was " + counts[key]);
        }
    }

    private static void replayCountsHits() {
        // Worked by hand, capacity 2. LRU: M M H M H M; FIFO: M M H M M M.
        int[] keys = {1, 2, 1, 3, 1, 2};
        equal(2, Benchmark.replay(new LRUCache(2), keys), "LRU hits");
        equal(2, Benchmark.replay(new LinkedHashMapCache(2), keys), "LinkedHashMap hits");
        equal(1, Benchmark.replay(new FIFOCache(2), keys), "FIFO hits");
        // A cyclic scan larger than the cache always evicts a key just before it is needed.
        int[] scan = WorkloadGenerator.scan(100, 5);
        for (String variant : Benchmark.VARIANTS) {
            equal(0, Benchmark.replay(Benchmark.create(variant, 4), scan), variant + " scan hits");
            equal(95, Benchmark.replay(Benchmark.create(variant, 5), scan), variant + " scan fits");
        }
    }

    private static void lruVariantsHaveEqualHits() {
        int[] keys = WorkloadGenerator.zipf(50000, 1000, 1.0, 7);
        for (int capacity : new int[] {1, 10, 100, 999}) {
            equal(Benchmark.replay(new LinkedHashMapCache(capacity), keys),
                    Benchmark.replay(new LRUCache(capacity), keys), "hits at capacity " + capacity);
        }
    }

    private static void equal(int expected, int actual, String context) {
        check(expected == actual, context + ": expected " + expected + ", got " + actual);
    }

    private static void check(boolean condition, String context) {
        if (!condition) {
            throw new AssertionError(context);
        }
    }

    private static void rejects(Runnable action, String context) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError(context + ": expected IllegalArgumentException");
    }
}
