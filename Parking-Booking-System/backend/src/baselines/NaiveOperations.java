package baselines;

import dsa.BookingIntervalTree;
import dsa.BookingIntervalTree.Interval;
import dsa.ParkingTrie;
import dsa.SlotMinHeap;
import dsa.SlotMinHeap.Candidate;
import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

public final class NaiveOperations {
    private NaiveOperations() {}

    public static <K, T> T findByKey(Iterable<T> items, K key, Function<T, K> keyOf) {
        for (T item : items) {
            if (Objects.equals(keyOf.apply(item), key)) return item;
        }
        return null;
    }

    public static boolean hasOverlap(Iterable<Interval> intervals, Instant start, Instant end,
                                     int excludedBookingId) {
        BookingIntervalTree.validateWindow(start, end);
        for (Interval interval : intervals) {
            if (interval.bookingId() != excludedBookingId && interval.overlaps(start, end)) return true;
        }
        return false;
    }

    public static Candidate bestSlot(Iterable<Candidate> candidates) {
        Candidate best = null;
        for (Candidate candidate : candidates) {
            if (best == null || SlotMinHeap.ORDER.compare(candidate, best) < 0) best = candidate;
        }
        return best;
    }

    public static <T> List<T> findByPrefix(Iterable<T> items, String prefix,
                                          Function<T, String> textOf) {
        String key = ParkingTrie.normalizeKey(prefix);
        var matches = new LinkedHashSet<T>();
        for (T item : items) {
            String text = ParkingTrie.normalizeKey(textOf.apply(item));
            if (!text.isEmpty() && text.startsWith(key)) matches.add(item);
        }
        return List.copyOf(matches);
    }

    public static <T> void selectionSort(T[] items, Comparator<? super T> order) {
        for (int left = 0; left < items.length - 1; left++) {
            int minimum = left;
            for (int index = left + 1; index < items.length; index++) {
                if (order.compare(items[index], items[minimum]) < 0) minimum = index;
            }
            T item = items[left];
            items[left] = items[minimum];
            items[minimum] = item;
        }
    }
}
