package dsa;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;

/**
 * Trie gợi ý tên hoặc địa chỉ bãi theo tiền tố. Dùng trong ParkingManagerService.suggestLots.
 */
public final class ParkingTrie<T> {
    private static final class Node<T> {
        final TreeMap<Integer, Node<T>> children = new TreeMap<>();
        final LinkedHashSet<T> values = new LinkedHashSet<>();
    }

    private final Node<T> root = new Node<>();

    public void insert(String text, T value) {
        String key = normalizeKey(text);
        if (key.isEmpty()) return;
        java.util.Objects.requireNonNull(value, "value");
        Node<T> node = root;
        for (int offset = 0; offset < key.length();) {
            int character = key.codePointAt(offset);
            node = node.children.computeIfAbsent(character, ignored -> new Node<>());
            offset += Character.charCount(character);
        }
        node.values.add(value);
    }

    public List<T> searchPrefix(String text, int limit) {
        if (limit < 0) throw new IllegalArgumentException("Limit cannot be negative");
        if (limit == 0) return List.of();
        String prefix = normalizeKey(text);
        Node<T> node = root;
        for (int offset = 0; offset < prefix.length();) {
            int character = prefix.codePointAt(offset);
            node = node.children.get(character);
            if (node == null) return List.of();
            offset += Character.charCount(character);
        }
        LinkedHashSet<T> matches = new LinkedHashSet<>();
        collect(node, limit, matches);
        return List.copyOf(matches);
    }

    // Collect terminals in character order. A lot indexed by name and address appears once.
    private static <T> void collect(Node<T> node, int limit, LinkedHashSet<T> matches) {
        for (T value : node.values) {
            matches.add(value);
            if (matches.size() == limit) return;
        }
        for (Node<T> child : node.children.values()) {
            collect(child, limit, matches);
            if (matches.size() == limit) return;
        }
    }

    public static String normalizeKey(String text) {
        return java.text.Normalizer.normalize(text.strip().toLowerCase(Locale.ROOT),
                java.text.Normalizer.Form.NFC);
    }
}
