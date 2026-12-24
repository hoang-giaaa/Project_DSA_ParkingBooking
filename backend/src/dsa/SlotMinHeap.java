package dsa;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Objects;
import model.ParkingBay;

/**
 * Min-heap gợi ý ô đỗ theo độ phù hợp với xe, khoảng cách và mã ô. Dùng trong BookingService.preview.
 */
public final class SlotMinHeap {
    public static final class Candidate {
        private final ParkingBay bay;
        private final int fitRank;
        private final BigDecimal distance;
        private final String bayNumber;

        public Candidate(ParkingBay bay, int fitRank) {
            this.bay = Objects.requireNonNull(bay, "bay");
            if (fitRank < 1) throw new IllegalArgumentException("Fit rank must be positive");
            this.fitRank = fitRank;
            // A mutable ParkingBay must not change the priority of an item already in the heap.
            this.distance = bay.getDistanceToExitM();
            this.bayNumber = Objects.requireNonNull(bay.getBayNumber(), "bay number");
        }

        public ParkingBay bay() {
            return bay;
        }
    }

    public static final Comparator<Candidate> ORDER = Comparator
            .comparingInt((Candidate candidate) -> candidate.fitRank)
            .thenComparing(candidate -> candidate.distance,
                    Comparator.nullsLast(BigDecimal::compareTo))
            .thenComparing(candidate -> candidate.bayNumber);

    private final ArrayList<Candidate> items;

    public SlotMinHeap() {
        items = new ArrayList<>();
    }

    // Build the heap bottom-up in O(n) when all candidates are already available.
    public SlotMinHeap(Collection<Candidate> candidates) {
        items = new ArrayList<>(candidates.size());
        for (Candidate candidate : candidates) items.add(Objects.requireNonNull(candidate));
        for (int index = items.size() / 2 - 1; index >= 0; index--) heapifyDown(index);
    }

    public void insert(Candidate candidate) {
        items.add(Objects.requireNonNull(candidate));
        heapifyUp(items.size() - 1);
    }

    public Candidate peek() {
        return items.isEmpty() ? null : items.get(0);
    }

    public Candidate extractMin() {
        Candidate minimum = peek();
        if (minimum == null) return null;
        Candidate last = items.remove(items.size() - 1);
        if (!items.isEmpty()) {
            items.set(0, last);
            heapifyDown(0);
        }
        return minimum;
    }

    // Only the new item can violate the order between a parent and its children.
    private void heapifyUp(int index) {
        while (index > 0) {
            int parent = (index - 1) / 2;
            if (ORDER.compare(items.get(parent), items.get(index)) <= 0) return;
            swap(index, parent);
            index = parent;
        }
    }

    // Move the root down by exchanging it with its smaller child.
    private void heapifyDown(int index) {
        while (index < items.size() / 2) {
            int child = 2 * index + 1;
            int right = child + 1;
            if (right < items.size() && ORDER.compare(items.get(right), items.get(child)) < 0) {
                child = right;
            }
            if (ORDER.compare(items.get(index), items.get(child)) <= 0) return;
            swap(index, child);
            index = child;
        }
    }

    private void swap(int first, int second) {
        Candidate item = items.get(first);
        items.set(first, items.get(second));
        items.set(second, item);
    }
}
