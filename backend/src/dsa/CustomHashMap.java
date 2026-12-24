package dsa;

import java.util.Objects;

/**
 * Bảng băm tổng quát. BookingService.preview dùng để tra cứu hạng tương thích và lịch đặt theo ô đỗ.
 */
public final class CustomHashMap<K, V> {
    private static final class Entry<K, V> {
        final K key;
        V value;
        Entry<K, V> next;

        Entry(K key, V value, Entry<K, V> next) {
            this.key = key;
            this.value = value;
            this.next = next;
        }
    }

    private Entry<K, V>[] buckets = newBuckets(16);
    private int size;

    public int size() {
        return size;
    }

    public V get(K key) {
        for (Entry<K, V> entry = buckets[index(key)]; entry != null; entry = entry.next) {
            if (entry.key.equals(key)) return entry.value;
        }
        return null;
    }

    public void put(K key, V value) {
        Objects.requireNonNull(value, "value");
        int bucket = index(key);
        for (Entry<K, V> entry = buckets[bucket]; entry != null; entry = entry.next) {
            if (entry.key.equals(key)) {
                entry.value = value;
                return;
            }
        }
        if (size >= buckets.length - buckets.length / 4) {
            resize();
            bucket = index(key);
        }
        buckets[bucket] = new Entry<>(key, value, buckets[bucket]);
        size++;
    }

    public V remove(K key) {
        int bucket = index(key);
        Entry<K, V> previous = null;
        for (Entry<K, V> entry = buckets[bucket]; entry != null; entry = entry.next) {
            if (entry.key.equals(key)) {
                if (previous == null) buckets[bucket] = entry.next;
                else previous.next = entry.next;
                size--;
                return entry.value;
            }
            previous = entry;
        }
        return null;
    }

    // String.hashCode uses a polynomial hash. Mix the high bits before taking the bucket.
    private int index(K key) {
        int hash = key.hashCode();
        return (hash ^ (hash >>> 16)) & (buckets.length - 1);
    }

    private void resize() {
        Entry<K, V>[] oldBuckets = buckets;
        buckets = newBuckets(Math.multiplyExact(oldBuckets.length, 2));
        for (Entry<K, V> head : oldBuckets) {
            while (head != null) {
                Entry<K, V> next = head.next;
                int bucket = index(head.key);
                head.next = buckets[bucket];
                buckets[bucket] = head;
                head = next;
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static <K, V> Entry<K, V>[] newBuckets(int capacity) {
        return (Entry<K, V>[]) new Entry<?, ?>[capacity];
    }
}
