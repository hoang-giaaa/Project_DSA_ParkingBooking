package dsa;

import java.util.Comparator;

/**
 * MergeSort và QuickSort sắp xếp lịch sử trong BookingService, tên bãi và doanh thu trong ParkingManagerService.
 */
public final class SortingAlgorithms {
    private SortingAlgorithms() {}

    public static <T> void mergeSort(T[] items, Comparator<? super T> order) {
        mergeSort(items, items.clone(), 0, items.length, order);
    }

    private static <T> void mergeSort(T[] items, T[] buffer, int from, int until,
                                      Comparator<? super T> order) {
        if (until - from < 2) return;
        int middle = from + (until - from) / 2;
        mergeSort(items, buffer, from, middle, order);
        mergeSort(items, buffer, middle, until, order);
        System.arraycopy(items, from, buffer, from, until - from);

        // Take from the left half on a tie to preserve the original order.
        int left = from;
        int right = middle;
        for (int index = from; index < until; index++) {
            if (right == until || (left < middle && order.compare(buffer[left], buffer[right]) <= 0)) {
                items[index] = buffer[left++];
            } else {
                items[index] = buffer[right++];
            }
        }
    }

    public static <T> void quickSort(T[] items, Comparator<? super T> order) {
        quickSort(items, 0, items.length - 1, order);
    }

    private static <T> void quickSort(T[] items, int low, int high, Comparator<? super T> order) {
        while (low < high) {
            T pivot = median(items[low], items[low + (high - low) / 2], items[high], order);
            int less = low;
            int index = low;
            int greater = high;
            // Keep a single middle partition for all keys equal to the pivot.
            while (index <= greater) {
                int comparison = order.compare(items[index], pivot);
                if (comparison < 0) swap(items, less++, index++);
                else if (comparison > 0) swap(items, index, greater--);
                else index++;
            }

            // Recurse only into the smaller side to bound stack depth.
            if (less - low < high - greater) {
                quickSort(items, low, less - 1, order);
                low = greater + 1;
            } else {
                quickSort(items, greater + 1, high, order);
                high = less - 1;
            }
        }
    }

    private static <T> T median(T first, T middle, T last, Comparator<? super T> order) {
        if (order.compare(first, middle) > 0) return median(middle, first, last, order);
        if (order.compare(middle, last) <= 0) return middle;
        return order.compare(first, last) <= 0 ? last : first;
    }

    private static <T> void swap(T[] items, int first, int second) {
        T item = items[first];
        items[first] = items[second];
        items[second] = item;
    }
}
