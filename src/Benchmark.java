import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Locale;

/**
 * Compares hit ratio and time per request of the three caches on the same workloads.
 * A request is a get followed, on a miss, by a put, as in an application that loads
 * missing data into its cache. Loading itself is not simulated.
 */
public final class Benchmark {
    static final String[] WORKLOADS = {"zipf", "uniform", "scan"};
    static final String[] VARIANTS = {"LRUCache", "LinkedHashMap", "FIFO"};

    private static final int REQUESTS = 1_000_000;
    private static final int KEY_SPACE = 100_000;
    private static final int[] CAPACITIES = {100, 1_000, 10_000, 50_000};
    private static final double ZIPF_EXPONENT = 1.0;
    private static final long SEED = 2026L;
    private static final int WARMUP_RUNS = 5;
    private static final int MEASURED_RUNS = 10;

    private Benchmark() {
    }

    public static void main(String[] args) throws IOException {
        System.out.printf(Locale.ROOT, "Java %s, %d requests, %d keys, %d warm-up + %d measured runs%n",
                System.getProperty("java.version"), REQUESTS, KEY_SPACE, WARMUP_RUNS, MEASURED_RUNS);
        int[][] workloads = new int[WORKLOADS.length][];
        for (int w = 0; w < WORKLOADS.length; w++) {
            workloads[w] = workload(WORKLOADS[w]);
        }
        warmUp(workloads);

        Path directory = Files.createDirectories(Paths.get("results"));
        try (PrintWriter raw = new PrintWriter(Files.newBufferedWriter(directory.resolve("raw.csv")));
             PrintWriter summary = new PrintWriter(Files.newBufferedWriter(directory.resolve("summary.csv")))) {
            raw.print("workload,capacity,variant,run,hit_ratio,ns_per_request\n");
            summary.print("workload,capacity,variant,runs,hit_ratio,median_ns,min_ns,max_ns\n");
            System.out.printf("%-8s %8s  %-13s %9s %10s %8s %8s%n",
                    "workload", "capacity", "variant", "hit ratio", "median ns", "min ns", "max ns");
            for (int w = 0; w < WORKLOADS.length; w++) {
                for (int capacity : CAPACITIES) {
                    measure(WORKLOADS[w], workloads[w], capacity, raw, summary);
                }
            }
        }
        System.out.println("Wrote results/raw.csv and results/summary.csv");
    }

    static int[] workload(String name) {
        switch (name) {
            case "zipf":
                return WorkloadGenerator.zipf(REQUESTS, KEY_SPACE, ZIPF_EXPONENT, SEED);
            case "uniform":
                return WorkloadGenerator.uniform(REQUESTS, KEY_SPACE, SEED);
            case "scan":
                return WorkloadGenerator.scan(REQUESTS, KEY_SPACE);
            default:
                throw new IllegalArgumentException("Unknown workload: " + name);
        }
    }

    static Cache create(String variant, int capacity) {
        switch (variant) {
            case "LRUCache":
                return new LRUCache(capacity);
            case "LinkedHashMap":
                return new LinkedHashMapCache(capacity);
            case "FIFO":
                return new FIFOCache(capacity);
            default:
                throw new IllegalArgumentException("Unknown variant: " + variant);
        }
    }

    /** Sends every request to the cache and returns the number of hits. */
    static int replay(Cache cache, int[] keys) {
        int hits = 0;
        for (int key : keys) {
            // Stored values equal their keys, so they are never -1 and -1 always means a miss.
            if (cache.get(key) == -1) {
                cache.put(key, key);
            } else {
                hits++;
            }
        }
        return hits;
    }

    /** Runs every variant on every workload so the JIT has compiled all of them before timing. */
    private static void warmUp(int[][] workloads) {
        for (int run = 0; run < WARMUP_RUNS; run++) {
            for (int[] keys : workloads) {
                for (int capacity : CAPACITIES) {
                    for (String variant : VARIANTS) {
                        replay(create(variant, capacity), keys);
                    }
                }
            }
        }
    }

    private static void measure(String workload, int[] keys, int capacity,
                                PrintWriter raw, PrintWriter summary) {
        double[][] times = new double[VARIANTS.length][MEASURED_RUNS];
        double[] hitRatios = new double[VARIANTS.length];
        for (int run = 0; run < MEASURED_RUNS; run++) {
            for (int i = 0; i < VARIANTS.length; i++) {
                // Rotate the order so that no variant always runs first.
                int v = (run + i) % VARIANTS.length;
                Cache cache = create(VARIANTS[v], capacity);
                System.gc();
                long start = System.nanoTime();
                int hits = replay(cache, keys);
                times[v][run] = (double) (System.nanoTime() - start) / keys.length;
                hitRatios[v] = (double) hits / keys.length;
                raw.printf(Locale.ROOT, "%s,%d,%s,%d,%.6f,%.2f\n",
                        workload, capacity, VARIANTS[v], run + 1, hitRatios[v], times[v][run]);
            }
        }
        for (int v = 0; v < VARIANTS.length; v++) {
            double[] sorted = times[v];
            Arrays.sort(sorted);
            double median = (sorted[(MEASURED_RUNS - 1) / 2] + sorted[MEASURED_RUNS / 2]) / 2;
            double min = sorted[0];
            double max = sorted[MEASURED_RUNS - 1];
            summary.printf(Locale.ROOT, "%s,%d,%s,%d,%.6f,%.2f,%.2f,%.2f\n",
                    workload, capacity, VARIANTS[v], MEASURED_RUNS, hitRatios[v], median, min, max);
            System.out.printf(Locale.ROOT, "%-8s %8d  %-13s %8.2f%% %10.1f %8.1f %8.1f%n",
                    workload, capacity, VARIANTS[v], 100 * hitRatios[v], median, min, max);
        }
    }
}
