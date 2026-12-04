package net.night.ipreforged.core.plan;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class LoadPlan {

    private final Map<String, Map<Long, Integer>> chunks = new HashMap<>();
    private final Map<String, Set<Long>> focuses = new HashMap<>();
    private final Map<String, Long> firstFocus = new HashMap<>();
    private int size;

    public static long key(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL);
    }

    public static int keyX(long key) {
        return (int) (key >> 32);
    }

    public static int keyZ(long key) {
        return (int) key;
    }

    public boolean add(String dimension, int chunkX, int chunkZ, int level, int cap) {
        Map<Long, Integer> dim = chunks.computeIfAbsent(dimension, k -> new HashMap<>());
        long k = key(chunkX, chunkZ);
        Integer old = dim.get(k);
        if (old == null) {
            if (size >= cap) {
                return false;
            }
            dim.put(k, level);
            size++;
        } else if (level < old) {
            dim.put(k, level);
        }
        return true;
    }

    public void addDisc(String dimension, double blockX, double blockZ, int radiusChunks, int level, int cap) {
        int cx = (int) Math.floor(blockX) >> 4;
        int cz = (int) Math.floor(blockZ) >> 4;
        focuses.computeIfAbsent(dimension, k -> new HashSet<>()).add(key(cx, cz));
        firstFocus.putIfAbsent(dimension, key(cx, cz));
        int r2 = radiusChunks * radiusChunks;
        for (int ring = 0; ring <= radiusChunks; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                for (int dz = -ring; dz <= ring; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring || dx * dx + dz * dz > r2) {
                        continue;
                    }
                    if (!add(dimension, cx + dx, cz + dz, level, cap)) {
                        return;
                    }
                }
            }
        }
    }

    public boolean nearFocus(String dimension, int chunkX, int chunkZ, int radius) {
        Set<Long> centres = focuses.get(dimension);
        if (centres == null) {
            return false;
        }
        for (long c : centres) {
            if (Math.abs(keyX(c) - chunkX) <= radius && Math.abs(keyZ(c) - chunkZ) <= radius) {
                return true;
            }
        }
        return false;
    }

    public Set<Long> focusesOf(String dimension) {
        Set<Long> centres = focuses.get(dimension);
        return centres == null ? Set.of() : Collections.unmodifiableSet(centres);
    }

    public Long firstFocus(String dimension) {
        return firstFocus.get(dimension);
    }

    public boolean contains(String dimension, int chunkX, int chunkZ) {
        Map<Long, Integer> dim = chunks.get(dimension);
        return dim != null && dim.containsKey(key(chunkX, chunkZ));
    }

    public int levelOf(String dimension, int chunkX, int chunkZ) {
        Map<Long, Integer> dim = chunks.get(dimension);
        if (dim == null) {
            return -1;
        }
        Integer l = dim.get(key(chunkX, chunkZ));
        return l == null ? -1 : l;
    }

    public Set<String> dimensions() {
        return Collections.unmodifiableSet(chunks.keySet());
    }

    public Set<Long> chunksOf(String dimension) {
        Map<Long, Integer> dim = chunks.get(dimension);
        return dim == null ? Set.of() : Collections.unmodifiableSet(dim.keySet());
    }

    public int size() {
        return size;
    }

    public Map<String, Set<Long>> minus(LoadPlan other) {
        Map<String, Set<Long>> out = new HashMap<>();
        for (Map.Entry<String, Map<Long, Integer>> e : chunks.entrySet()) {
            Set<Long> theirs = other.chunksOf(e.getKey());
            Set<Long> diff = new HashSet<>();
            for (Long k : e.getValue().keySet()) {
                if (!theirs.contains(k)) {
                    diff.add(k);
                }
            }
            if (!diff.isEmpty()) {
                out.put(e.getKey(), diff);
            }
        }
        return out;
    }
}
