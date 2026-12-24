package dsa;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Cây khoảng AVL tìm các lượt đặt trùng khung giờ trên một ô đỗ. Dùng trong BookingService.preview.
 */
public final class BookingIntervalTree {
    public record Interval(int bookingId, Instant start, Instant end) {
        public Interval {
            validateWindow(start, end);
        }

        public boolean overlaps(Instant from, Instant until) {
            return start.isBefore(until) && from.isBefore(end);
        }
    }

    private static final class Node {
        final Interval interval;
        Instant maxEnd;
        int height = 1;
        Node left;
        Node right;

        Node(Interval interval) {
            this.interval = interval;
            maxEnd = interval.end();
        }
    }

    private Node root;

    public void insert(Interval interval) {
        root = insert(root, java.util.Objects.requireNonNull(interval));
    }

    public boolean hasOverlap(Instant start, Instant end, int excludedBookingId) {
        validateWindow(start, end);
        return findOverlap(root, start, end, excludedBookingId);
    }

    public List<Interval> findOverlaps(Instant start, Instant end) {
        validateWindow(start, end);
        List<Interval> matches = new ArrayList<>();
        collect(root, start, end, matches);
        return matches;
    }

    public static void validateWindow(Instant start, Instant end) {
        if (start == null || end == null || !start.isBefore(end)) {
            throw new IllegalArgumentException("End time must be after start time");
        }
    }

    private static Node insert(Node node, Interval interval) {
        if (node == null) return new Node(interval);
        int comparison = interval.start().compareTo(node.interval.start());
        if (comparison == 0) comparison = Integer.compare(interval.bookingId(), node.interval.bookingId());
        if (comparison == 0) comparison = interval.end().compareTo(node.interval.end());
        if (comparison < 0) node.left = insert(node.left, interval);
        else if (comparison > 0) node.right = insert(node.right, interval);
        else return node;

        // AVL rotations keep the tree shallow even for bookings inserted in date order.
        refresh(node);
        int balance = height(node.left) - height(node.right);
        if (balance > 1) {
            if (height(node.left.left) < height(node.left.right)) node.left = rotateLeft(node.left);
            return rotateRight(node);
        }
        if (balance < -1) {
            if (height(node.right.right) < height(node.right.left)) node.right = rotateRight(node.right);
            return rotateLeft(node);
        }
        return node;
    }

    private static Node rotateLeft(Node node) {
        Node pivot = node.right;
        node.right = pivot.left;
        pivot.left = node;
        refresh(node);
        refresh(pivot);
        return pivot;
    }

    private static Node rotateRight(Node node) {
        Node pivot = node.left;
        node.left = pivot.right;
        pivot.right = node;
        refresh(node);
        refresh(pivot);
        return pivot;
    }

    private static int height(Node node) {
        return node == null ? 0 : node.height;
    }

    private static void refresh(Node node) {
        node.height = 1 + Math.max(height(node.left), height(node.right));
        node.maxEnd = node.interval.end();
        if (node.left != null && node.left.maxEnd.isAfter(node.maxEnd)) node.maxEnd = node.left.maxEnd;
        if (node.right != null && node.right.maxEnd.isAfter(node.maxEnd)) node.maxEnd = node.right.maxEnd;
    }

    private static boolean findOverlap(Node node, Instant start, Instant end, int excludedId) {
        if (node == null || !node.maxEnd.isAfter(start)) return false;
        if (node.interval.bookingId() != excludedId && node.interval.overlaps(start, end)) return true;
        return findOverlap(node.left, start, end, excludedId)
                || (node.interval.start().isBefore(end) && findOverlap(node.right, start, end, excludedId));
    }

    private static void collect(Node node, Instant start, Instant end, List<Interval> matches) {
        if (node == null || !node.maxEnd.isAfter(start)) return;
        collect(node.left, start, end, matches);
        if (!node.interval.start().isBefore(end)) return;
        if (node.interval.overlaps(start, end)) matches.add(node.interval);
        collect(node.right, start, end, matches);
    }
}
