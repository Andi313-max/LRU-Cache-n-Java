import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Random;

/** Generates reproducible sequences of requested keys in the range [0, keySpace). */
public final class WorkloadGenerator {
    private static final int SAMPLE_SIZE = 1000;

    private WorkloadGenerator() {
    }

    /** Key k is requested with probability proportional to 1 / (k + 1)^exponent. */
    public static int[] zipf(int requests, int keySpace, double exponent, long seed) {
        validate(requests, keySpace);
        if (!Double.isFinite(exponent) || exponent < 0) {
            throw new IllegalArgumentException("Zipf exponent must be finite and non-negative");
        }
        double[] cumulative = new double[keySpace];
        double sum = 0;
        for (int key = 0; key < keySpace; key++) {
            sum += 1 / Math.pow(key + 1, exponent);
            cumulative[key] = sum;
        }
        Random random = new Random(seed);
        int[] keys = new int[requests];
        for (int i = 0; i < requests; i++) {
            int index = Arrays.binarySearch(cumulative, random.nextDouble() * sum);
            keys[i] = Math.min(index >= 0 ? index : -index - 1, keySpace - 1);
        }
        return keys;
    }

    /** Every key is equally likely. */
    public static int[] uniform(int requests, int keySpace, long seed) {
        validate(requests, keySpace);
        Random random = new Random(seed);
        int[] keys = new int[requests];
        for (int i = 0; i < requests; i++) {
            keys[i] = random.nextInt(keySpace);
        }
        return keys;
    }

    /** Repeated pass over all keys: 0, 1, ..., keySpace - 1, 0, 1, ... */
    public static int[] scan(int requests, int keySpace) {
        validate(requests, keySpace);
        int[] keys = new int[requests];
        for (int i = 0; i < requests; i++) {
            keys[i] = i % keySpace;
        }
        return keys;
    }

    /** Writes the first requests of each benchmark workload to data/ for inspection. */
    public static void main(String[] args) throws IOException {
        Path directory = Files.createDirectories(Paths.get("data"));
        for (String workload : Benchmark.WORKLOADS) {
            Path file = directory.resolve(workload + "-sample.csv");
            try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(file))) {
                out.print("key\n");
                int[] keys = Benchmark.workload(workload);
                for (int i = 0; i < SAMPLE_SIZE; i++) {
                    out.print(keys[i] + "\n");
                }
            }
            System.out.println("Wrote " + file);
        }
    }

    private static void validate(int requests, int keySpace) {
        if (requests < 0 || keySpace <= 0) {
            throw new IllegalArgumentException("Requests must be non-negative and key space positive");
        }
    }
}
