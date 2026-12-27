package br.com.wdc.petshop.domain.category;

import java.util.LinkedHashMap;
import java.util.Map;

/** The top category of each category: the root of its path (itself for a root). */
public final class CategoryRoots {

    /** How deep the walk up the tree goes (a cycle, which the writes do not make, ends there). */
    private static final int MAX_DEPTH = 10;

    private CategoryRoots() {
    }

    /** By id, from each category's parent ({@code null} for a root). */
    public static Map<Long, Long> of(Map<Long, Long> parents) {
        var roots = new LinkedHashMap<Long, Long>();
        for (var id : parents.keySet()) {
            var current = id;
            for (var depth = 0; depth < MAX_DEPTH; depth++) {
                var parent = parents.get(current);
                if (parent == null || !parents.containsKey(parent)) {
                    break;
                }
                current = parent;
            }
            roots.put(id, current);
        }
        return roots;
    }
}
