package benchmark;

import baselines.NaiveOperations;
import dsa.BookingIntervalTree;
import dsa.BookingIntervalTree.Interval;
import dsa.CustomHashMap;
import dsa.SlotMinHeap;
import dsa.SlotMinHeap.Candidate;
import dsa.SortingAlgorithms;
import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.function.IntUnaryOperator;
import model.ParkingBay;

public final class PerformanceBenchmark {
    private static final String HEADER = "request_id,lot_name,bay_number,start_time,end_time";
    private static final int[] SIZES = {1_000, 5_000, 10_000, 50_000, 100_000};
    private static final int QUERY_ROUNDS = 100;
    private static final int BATCH_SIZE = 16;
    private static final int SORT_ROUNDS = 3;
    private static final int DEFAULT_SELECTION_LIMIT = 10_000;
    private static final Comparator<Request> BY_START = Comparator
            .comparingLong((Request request) -> request.interval().start().getEpochSecond())
            .thenComparingInt(request -> request.interval().bookingId());
    private static volatile int resultSink;

    private record Request(String key, String bay, Interval interval) {}
    private record ConflictQuery(String bay, Instant start, Instant end) {}

    @FunctionalInterface
    private interface Sorter {
        void sort(Request[] items, Comparator<Request> comparator);
    }

    private PerformanceBenchmark() {}

    public static void main(String[] args) throws IOException {
        boolean fullSort = args.length == 4 && "--full-sort".equals(args[3]);
        if (args.length != 3 && !fullSort) {
            throw new IllegalArgumentException("Usage: PerformanceBenchmark off-peak.csv peak.csv results.csv [--full-sort]");
        }
        var offPeak = readRequests(Path.of(args[0]));
        var peak = readRequests(Path.of(args[1]));
        try (var output = new PrintWriter(Files.newBufferedWriter(Path.of(args[2])))) {
            output.println("profile,n,task,algorithm,rounds,operations_per_round,mean_ms_per_operation,"
                    + "median_ms_per_operation,mean_heap_delta_bytes,index_build_ms,index_heap_delta_bytes");
            runScenario("off-peak", offPeak, output, fullSort);
            runScenario("peak", peak, output, fullSort);
            if (output.checkError()) throw new IOException("Could not write benchmark CSV");
        }
    }

    private static List<Request> readRequests(Path path) throws IOException {
        var requests = new ArrayList<Request>(SIZES[SIZES.length - 1]);
        var ids = new java.util.HashSet<Integer>();
        try (var input = Files.newBufferedReader(path)) {
            if (!HEADER.equals(input.readLine())) throw new IOException("Unexpected CSV header: " + path);
            for (String line; (line = input.readLine()) != null;) {
                String[] fields = line.split(",", -1);
                if (fields.length != 5 || fields[1].isBlank() || fields[2].isBlank()) {
                    throw new IOException("Expected generated CSV row at line " + (requests.size() + 2));
                }
                int id = Integer.parseInt(fields[0]);
                if (id <= 0 || !ids.add(id)) throw new IOException("Invalid or repeated request ID: " + id);
                Instant start = parseTime(fields[3]);
                Instant end = parseTime(fields[4]);
                requests.add(new Request(fields[0], fields[1] + "/" + fields[2], new Interval(id, start, end)));
            }
        }
        if (requests.size() < SIZES[SIZES.length - 1]) throw new IOException("Need at least 100000 rows: " + path);
        return requests;
    }

    private static Instant parseTime(String value) {
        return LocalDateTime.parse(value.replace(' ', 'T')).toInstant(ZoneOffset.UTC);
    }

    private static void runScenario(String profile, List<Request> requests, PrintWriter output, boolean fullSort) {
        for (int size : SIZES) {
            var input = requests.subList(0, size);
            var run = new Experiment(profile, size, output);
            var random = new Random(42);
            runLookup(run, input, random);
            runConflicts(run, input, random);
            runHeap(run, input);
            runSorts(run, input, fullSort);
            output.flush();
            System.out.printf(Locale.ROOT, "%s N=%d verified%n", profile, size);
        }
    }

    private static void runLookup(Experiment run, List<Request> input, Random random) {
        var map = new CustomHashMap<String, Request>();
        long heapBefore = usedHeap();
        long start = System.nanoTime();
        for (Request row : input) map.put(row.key(), row);
        var setup = new Setup(System.nanoTime() - start, usedHeap() - heapBefore);

        String[] probes = new String[(QUERY_ROUNDS + 5) * BATCH_SIZE];
        for (int i = 0; i < probes.length; i++) {
            probes[i] = i % 2 == 0 ? new String(input.get(random.nextInt(input.size())).key()) : "missing-" + i;
        }
        IntUnaryOperator linear = i -> {
            Request result = NaiveOperations.findByKey(input, probes[i], Request::key);
            return result == null ? 0 : result.interval().bookingId();
        };
        IntUnaryOperator indexed = i -> {
            Request result = map.get(probes[i]);
            return result == null ? 0 : result.interval().bookingId();
        };
        run.compare("lookup", "linear", linear, null, "hash_map", indexed, setup);
    }

    private static void runConflicts(Experiment run, List<Request> input, Random random) {
        var groups = new HashMap<String, List<Interval>>();
        var trees = new HashMap<String, BookingIntervalTree>();
        long heapBefore = usedHeap();
        long start = System.nanoTime();
        for (Request row : input) groups.computeIfAbsent(row.bay(), ignored -> new ArrayList<>()).add(row.interval());
        var linearSetup = new Setup(System.nanoTime() - start, usedHeap() - heapBefore);
        heapBefore = usedHeap();
        start = System.nanoTime();
        for (Request row : input) {
            trees.computeIfAbsent(row.bay(), ignored -> new BookingIntervalTree()).insert(row.interval());
        }
        var treeSetup = new Setup(System.nanoTime() - start, usedHeap() - heapBefore);

        var probes = new ConflictQuery[(QUERY_ROUNDS + 5) * BATCH_SIZE];
        for (int i = 0; i < probes.length; i++) {
            Request row = input.get(random.nextInt(input.size()));
            Instant from = row.interval().start();
            if (i % 2 != 0) from = from.minusSeconds(86_400);
            probes[i] = new ConflictQuery(row.bay(), from, from.plusSeconds(900));
        }
        IntUnaryOperator linear = i -> {
            var q = probes[i];
            return NaiveOperations.hasOverlap(groups.get(q.bay()), q.start(), q.end(), 0) ? 1 : 0;
        };
        IntUnaryOperator indexed = i -> {
            var q = probes[i];
            return trees.get(q.bay()).hasOverlap(q.start(), q.end(), 0) ? 1 : 0;
        };
        run.compare("conflict", "linear_per_bay", linear, linearSetup, "interval_tree", indexed, treeSetup);
    }

    private static void runHeap(Experiment run, List<Request> input) {
        var candidates = new ArrayList<Candidate>(input.size());
        for (var row : input) {
            int id = row.interval().bookingId();
            var bay = new ParkingBay();
            bay.setBayNumber(row.key());
            bay.setDistanceToExitM(BigDecimal.valueOf(Math.floorMod(id * 31, 400)));
            candidates.add(new Candidate(bay, 1 + id % 3));
        }
        long heapBefore = usedHeap();
        long start = System.nanoTime();
        var heap = new SlotMinHeap(candidates);
        var setup = new Setup(System.nanoTime() - start, usedHeap() - heapBefore);
        if (NaiveOperations.bestSlot(candidates) != heap.peek()) throw new IllegalStateException("Best slot differs");
        run.compare("best_slot", "linear_min", ignored -> NaiveOperations.bestSlot(candidates).bay().getBayNumber().hashCode(),
                null, "min_heap", ignored -> {
                    Candidate best = heap.extractMin();
                    heap.insert(best);
                    return best.bay().getBayNumber().hashCode();
                }, setup);
    }

    private static void runSorts(Experiment run, List<Request> input, boolean fullSort) {
        Request[] items = input.toArray(Request[]::new);
        Request[] expected = items.clone();
        Arrays.sort(expected, BY_START);
        if (fullSort || items.length <= DEFAULT_SELECTION_LIMIT) {
            run.sort("selection_sort", NaiveOperations::selectionSort, items, expected);
        } else {
            run.output().printf(Locale.ROOT, "%s,%d,sort,selection_sort,0,1,,,,,%n", run.profile(), run.size());
        }
        run.sort("merge_sort", SortingAlgorithms::mergeSort, items, expected);
        run.sort("quick_sort", SortingAlgorithms::quickSort, items, expected);
    }

    private static long usedHeap() {
        Runtime runtime = Runtime.getRuntime();
        return runtime.totalMemory() - runtime.freeMemory();
    }

    private record Setup(long nanos, long heapBytes) {}

    private record Experiment(String profile, int size, PrintWriter output) {
        void compare(String task, String baselineName, IntUnaryOperator baseline, Setup baselineSetup,
                     String optimizedName, IntUnaryOperator optimized, Setup optimizedSetup) {
            for (int i = 0; i < (QUERY_ROUNDS + 5) * BATCH_SIZE; i++) {
                if (baseline.applyAsInt(i) != optimized.applyAsInt(i)) {
                    throw new IllegalStateException("Different results for " + task + " at probe " + i);
                }
            }
            long[] baselineTimes = new long[QUERY_ROUNDS];
            long[] optimizedTimes = new long[QUERY_ROUNDS];
            long baselineHeap = 0;
            long optimizedHeap = 0;
            for (int round = 0; round < QUERY_ROUNDS; round++) {
                int from = (round + 5) * BATCH_SIZE;
                // Alternate which algorithm runs first in each pair.
                if (round % 2 == 0) {
                    baselineHeap += measureBatch(baseline, from, baselineTimes, round);
                    optimizedHeap += measureBatch(optimized, from, optimizedTimes, round);
                } else {
                    optimizedHeap += measureBatch(optimized, from, optimizedTimes, round);
                    baselineHeap += measureBatch(baseline, from, baselineTimes, round);
                }
            }
            write(task, baselineName, baselineTimes, BATCH_SIZE, baselineHeap, baselineSetup);
            write(task, optimizedName, optimizedTimes, BATCH_SIZE, optimizedHeap, optimizedSetup);
        }

        private static long measureBatch(IntUnaryOperator operation, int from, long[] samples, int round) {
            long heapBefore = usedHeap();
            int checksum = 1;
            long start = System.nanoTime();
            for (int i = from; i < from + BATCH_SIZE; i++) checksum = 31 * checksum + operation.applyAsInt(i);
            samples[round] = System.nanoTime() - start;
            long heapDelta = usedHeap() - heapBefore;
            resultSink = checksum;
            return heapDelta;
        }

        void sort(String name, Sorter sorter, Request[] input, Request[] expected) {
            sorter.sort(Arrays.copyOf(input, Math.min(input.length, 1_000)), BY_START);
            long[] samples = new long[SORT_ROUNDS];
            long heapDelta = 0;
            for (int round = 0; round < SORT_ROUNDS; round++) {
                Request[] copy = input.clone();
                long heapBefore = usedHeap();
                long start = System.nanoTime();
                sorter.sort(copy, BY_START);
                samples[round] = System.nanoTime() - start;
                heapDelta += usedHeap() - heapBefore;
                if (!Arrays.equals(copy, expected)) throw new IllegalStateException("Invalid result for " + name);
            }
            write("sort", name, samples, 1, heapDelta, null);
        }

        private void write(String task, String algorithm, long[] samples, int batchSize,
                           long heapDelta, Setup setup) {
            double mean = Arrays.stream(samples).average().orElseThrow();
            Arrays.sort(samples);
            double median = (samples[(samples.length - 1) / 2] + (double) samples[samples.length / 2]) / 2;
            double toMillisecondsPerOperation = 1_000_000.0 * batchSize;
            output.printf(Locale.ROOT, "%s,%d,%s,%s,%d,%d,%.9f,%.9f,%.1f,%s,%s%n",
                    profile, size, task, algorithm, samples.length, batchSize,
                    mean / toMillisecondsPerOperation, median / toMillisecondsPerOperation,
                    (double) heapDelta / samples.length,
                    setup == null ? "" : String.format(Locale.ROOT, "%.9f", setup.nanos() / 1_000_000.0),
                    setup == null ? "" : Long.toString(setup.heapBytes()));
        }
    }
}
