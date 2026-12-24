package net.night.ipreforged.core.portal;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/** Finds the dimension a mod's portal block leads to from the names alone. */
public final class DimensionGuess {

    private static final Set<String> NOISE = Set.of("portal", "portals", "block", "horizontal", "vertical", "flat", "the",
        "dimension", "dim", "custom", "world");

    /** Blocks that belong to a portal without being one: frame corners, stand-ins used in structures. */
    private static final Set<String> PARTS = Set.of("corner", "frame", "placeholder", "miniature");

    private DimensionGuess() {
    }

    /** Returns the dimension id, or null when no name or more than one fits. */
    public static String of(String block, Collection<String> dimensions) {
        for (String word : path(block).split("[_/.-]")) {
            if (PARTS.contains(word)) {
                return null;
            }
        }
        String namespace = namespace(block);
        String name = core(path(block));
        List<String> own = new ArrayList<>();
        for (String dimension : dimensions) {
            if (namespace(dimension).equals(namespace)) {
                own.add(dimension);
            }
        }
        if (!own.isEmpty()) {
            String match = byName(name, own, false);
            return match != null ? match : own.size() == 1 ? own.get(0) : null;
        }
        List<String> foreign = new ArrayList<>();
        for (String dimension : dimensions) {
            if (!namespace(dimension).equals("minecraft")) {
                foreign.add(dimension);
            }
        }
        return byName(name, foreign, true);
    }

    private static String byName(String name, List<String> dimensions, boolean namespaces) {
        if (name.length() < 3) {
            return null;
        }
        List<String> same = new ArrayList<>();
        List<String> close = new ArrayList<>();
        for (String dimension : dimensions) {
            String path = core(path(dimension));
            String space = namespace(dimension);
            if (path.equals(name) || (namespaces && space.equals(name))) {
                same.add(dimension);
            } else if (path.length() >= 3 && (path.contains(name) || name.contains(path))
                || (namespaces && space.contains(name))) {
                close.add(dimension);
            }
        }
        if (same.size() == 1) {
            return same.get(0);
        }
        return same.isEmpty() && close.size() == 1 ? close.get(0) : null;
    }

    static String core(String path) {
        StringBuilder out = new StringBuilder();
        for (String word : path.split("[_/.-]")) {
            if (!word.isEmpty() && !NOISE.contains(word)) {
                out.append(out.length() == 0 ? "" : "_").append(word);
            }
        }
        return out.toString();
    }

    private static String namespace(String id) {
        int colon = id.indexOf(':');
        return colon < 0 ? "minecraft" : id.substring(0, colon);
    }

    private static String path(String id) {
        return id.substring(id.indexOf(':') + 1);
    }
}
