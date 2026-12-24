import baselines.NaiveOperations;
import dsa.BookingIntervalTree;
import dsa.BookingIntervalTree.Interval;
import dsa.CustomHashMap;
import dsa.ParkingTrie;
import dsa.SlotMinHeap;
import dsa.SlotMinHeap.Candidate;
import dsa.SortingAlgorithms;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import model.ParkingBay;

public class PhaseTwoTests {
    public static void main(String[] args) {
        testHashMap();
        testIntervals();
        testHeap();
        testTrie();
        testSorting();
        System.out.println("All five DSA test groups passed.");
    }

    private static void testHashMap() {
        var map = new CustomHashMap<String, Integer>();
        equal("Aa".hashCode(), "BB".hashCode(), "test keys collide");
        map.put("Aa", 1);
        map.put("BB", 2);
        for (int key = 0; key < 10_000; key++) map.put("booking-" + key, key);
        for (int key = 0; key < 10_000; key++) equal(key, map.get("booking-" + key), "rehash");
        equal(1, map.get("Aa"), "first colliding key");
        equal(2, map.get("BB"), "second colliding key");
        map.put("Aa", 3);
        equal(10_002, map.size(), "replacement does not grow size");
        equal(3, map.remove("Aa"), "remove existing key");
        equal(null, map.get("Aa"), "removed key is absent");
        equal(2, map.get("BB"), "collision chain survives removal");
        equal(null, map.remove("missing"), "remove missing key");
        equal(10_001, map.size(), "successful removal shrinks size");
        equal("BB", NaiveOperations.findByKey(List.of("Aa", "BB"), "BB", value -> value),
                "linear lookup");
    }

    private static void testIntervals() {
        var tree = new BookingIntervalTree();
        tree.insert(interval(1, 10, 20));
        tree.insert(interval(2, 10, 15));
        equal(false, tree.hasOverlap(at(20), at(25), 0), "touching boundaries");
        equal(true, tree.hasOverlap(at(12), at(14), 1), "exclude one booking with matching start");
        equal(false, tree.hasOverlap(at(15), at(20), 1), "exclude sole match");
        equal(2, tree.findOverlaps(at(12), at(14)).size(), "both simultaneous matches reported");
        try {
            tree.hasOverlap(at(20), at(20), 0);
            throw new AssertionError("zero-length window accepted");
        } catch (IllegalArgumentException expected) {
            // Expected for an empty half-open interval.
        }

        var sorted = new BookingIntervalTree();
        for (int id = 1; id <= 100_000; id++) sorted.insert(interval(id, id * 2, id * 2 + 1));
        equal(true, sorted.hasOverlap(at(200_000), at(200_001), 0), "sorted input at scale");
        equal(false, sorted.hasOverlap(at(199_999), at(200_000), 0), "gap in sorted input");

        var random = new Random(42);
        var intervals = new ArrayList<Interval>();
        var mixed = new BookingIntervalTree();
        for (int id = 1; id <= 2_000; id++) {
            int start = random.nextInt(20_000);
            Interval interval = interval(id, start, start + 1 + random.nextInt(100));
            intervals.add(interval);
            mixed.insert(interval);
        }
        for (int query = 0; query < 400; query++) {
            Instant from = at(random.nextInt(20_100));
            Instant until = from.plusSeconds(1 + random.nextInt(100));
            int excluded = random.nextInt(2_001);
            equal(NaiveOperations.hasOverlap(intervals, from, until, excluded),
                    mixed.hasOverlap(from, until, excluded), "random overlap decision");
            var expected = new HashSet<Interval>();
            for (Interval interval : intervals) {
                if (interval.overlaps(from, until)) expected.add(interval);
            }
            List<Interval> matches = mixed.findOverlaps(from, until);
            equal(expected.size(), matches.size(), "random overlap count");
            equal(expected, new HashSet<>(matches), "random overlap results");
        }
    }

    private static void testHeap() {
        var incremental = new SlotMinHeap();
        equal(null, incremental.peek(), "no candidate in a full lot");
        equal(null, incremental.extractMin(), "extract from empty heap");
        var candidates = List.of(candidate("B", 1, 10), candidate("Z", 2, 1),
                candidate("C", 1, null), candidate("A", 1, 10), candidate("D", 1, 2));
        candidates.forEach(incremental::insert);
        var bulk = new SlotMinHeap(candidates);
        equal(NaiveOperations.bestSlot(candidates), bulk.peek(), "minimum matches linear scan");
        for (String expected : List.of("D", "A", "B", "C", "Z")) {
            equal(expected, bulk.extractMin().bay().getBayNumber(), "bulk heap order");
            equal(expected, incremental.extractMin().bay().getBayNumber(), "insert heap order");
        }
        equal(null, bulk.extractMin(), "heap drained");

        Candidate nearest = candidate("A", 1, 1);
        Candidate farther = candidate("B", 1, 10);
        var frozen = new SlotMinHeap(List.of(nearest, farther));
        nearest.bay().setDistanceToExitM(BigDecimal.valueOf(100));
        equal(nearest, frozen.extractMin(), "stored priority survives a change to the underlying bay");
        equal(farther, frozen.extractMin(), "remaining candidate after a model change");
    }

    private static void testTrie() {
        var trie = new ParkingTrie<String>();
        var keys = List.of("Bãi Đỗ Trung Tâm", "Bãi Đỗ Bắc", "Bãi Gần Ga", "Đường Lê Lợi", "🅿️ Riverside");
        keys.forEach(key -> trie.insert(key, key));
        trie.insert("Bãi Đỗ Lê Lợi", "Bãi Đỗ Trung Tâm");
        equal(List.of("Bãi Đỗ Bắc", "Bãi Đỗ Trung Tâm"), trie.searchPrefix("  BÃI ĐỖ ", 10),
                "case normalization and alias deduplication");
        equal(List.of("Bãi Đỗ Bắc"), trie.searchPrefix("Ba\u0303i Đô\u0303", 1),
                "decomposed accents and limit");
        equal(List.of("🅿️ Riverside"), trie.searchPrefix("🅿", 10), "supplementary character");
        equal(List.of(), trie.searchPrefix("Gần Ga", 10), "prefix is anchored");
        equal(List.of(), trie.searchPrefix("", 0), "zero limit");
        equal(new HashSet<>(NaiveOperations.findByPrefix(keys, "bãi", value -> value)),
                new HashSet<>(trie.searchPrefix("bãi", 10)), "prefix matches linear scan");
    }

    private record Row(int key, int position) {}

    private static void testSorting() {
        Comparator<Row> order = Comparator.comparingInt(Row::key);
        var random = new Random(17);
        for (int length : new int[] {0, 1, 2, 127, 1_000}) {
            Row[] original = new Row[length];
            for (int index = 0; index < length; index++) original[index] = new Row(random.nextInt(9), index);
            Row[] expected = original.clone();
            Arrays.sort(expected, order);
            Row[] merge = original.clone();
            SortingAlgorithms.mergeSort(merge, order);
            equal(Arrays.asList(expected), Arrays.asList(merge), "stable merge sort");
            Row[] quick = original.clone();
            SortingAlgorithms.quickSort(quick, order);
            Row[] naive = original.clone();
            NaiveOperations.selectionSort(naive, order);
            for (int index = 0; index < length; index++) {
                equal(expected[index].key(), quick[index].key(), "quick sort key order");
                equal(expected[index].key(), naive[index].key(), "selection sort key order");
            }
            equal(new HashSet<>(Arrays.asList(original)), new HashSet<>(Arrays.asList(quick)),
                    "quick sort preserves every row");
        }
        Integer[] identical = new Integer[100_000];
        Arrays.fill(identical, 5);
        SortingAlgorithms.quickSort(identical, Comparator.naturalOrder());
        equal(5, identical[99_999], "large equal-key partition");
    }

    private static Candidate candidate(String number, int rank, Integer distance) {
        var bay = new ParkingBay();
        bay.setBayNumber(number);
        if (distance != null) bay.setDistanceToExitM(BigDecimal.valueOf(distance));
        return new Candidate(bay, rank);
    }

    private static Interval interval(int id, int start, int end) {
        return new Interval(id, at(start), at(end));
    }

    private static Instant at(long seconds) {
        return Instant.ofEpochSecond(seconds);
    }

    private static void equal(Object expected, Object actual, String description) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(description + " expected " + expected + ", got " + actual);
        }
    }
}
