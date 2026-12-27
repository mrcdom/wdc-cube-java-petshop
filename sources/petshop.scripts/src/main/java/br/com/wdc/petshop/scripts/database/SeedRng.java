package br.com.wdc.petshop.scripts.database;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The seed's deterministic pseudo-random numbers: mulberry32, exactly as the TypeScript seed's {@code rng.ts} (the
 * same 32-bit integer arithmetic, so the same draws). Each domain of the seed has its own generator, seeded with the
 * hash of its name: changing how one domain draws does not shift the others.
 */
final class SeedRng {

    private int state;

    SeedRng(String seed) {
        this.state = hashText(seed);
    }

    /** A number in [0, 1). */
    double next() {
        this.state += 0x6d2b79f5;
        var t = this.state;
        t = (t ^ (t >>> 15)) * (t | 1);
        t ^= t + (t ^ (t >>> 7)) * (t | 61);
        return Integer.toUnsignedLong(t ^ (t >>> 14)) / 4294967296.0;
    }

    /** An integer in [min, max]. */
    int integer(int min, int max) {
        return min + (int) Math.floor(next() * (max - min + 1));
    }

    /** True with probability {@code p}. */
    boolean chance(double p) {
        return next() < p;
    }

    /** One item of the list. */
    <T> T pick(List<T> items) {
        return items.get((int) Math.floor(next() * items.size()));
    }

    /** One item, weighted. */
    <T> T weighted(List<Map.Entry<T, Integer>> items) {
        var total = 0.0;
        for (var item : items) {
            total += item.getValue();
        }
        var roll = next() * total;
        for (var item : items) {
            roll -= item.getValue();
            if (roll < 0) {
                return item.getKey();
            }
        }
        return items.getLast()
                .getKey();
    }

    /** {@code count} distinct items of the list (or all of them, if there are fewer). */
    <T> List<T> sample(List<T> items, int count) {
        var copy = new ArrayList<>(items);
        var n = Math.min(count, copy.size());
        for (var i = 0; i < n; i++) {
            var j = i + (int) Math.floor(next() * (copy.size() - i));
            var swap = copy.get(i);
            copy.set(i, copy.get(j));
            copy.set(j, swap);
        }
        return List.copyOf(copy.subList(0, n));
    }

    /** {@code count} random digits. */
    String digits(int count) {
        var text = new StringBuilder(count);
        for (var i = 0; i < count; i++) {
            text.append((int) Math.floor(next() * 10));
        }
        return text.toString();
    }

    /** The 32-bit FNV-1a hash of a text, over its UTF-16 code units (the domain's {@code hashText}). */
    static int hashText(String text) {
        var hash = 0x811c9dc5;
        for (var i = 0; i < text.length(); i++) {
            hash ^= text.charAt(i);
            hash *= 0x01000193;
        }
        return hash;
    }

    /** {@link #hashText} as the unsigned number JavaScript answers. */
    static long unsignedHash(String text) {
        return Integer.toUnsignedLong(hashText(text));
    }
}
