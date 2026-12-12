// © 2026 DefinitivTim
package de.definitivtim.greasedgears.lights;

import net.minecraft.core.BlockPos;
import toni.sodiumdynamiclights.DynamicLightSource;
import toni.sodiumdynamiclights.SodiumDynamicLights;

/**
 * The light sources of one snapshot, sorted by chunk section (16x16x16) with the positions they have in the current
 * phase. A lookup only visits the sections that can hold a source within reach of the position, and inside them
 * only the sources whose position of this phase is within reach.
 *
 * The light value itself is always computed by Sodium Dynamic Lights (maxDynamicLightLevel). The index only decides
 * which sources are asked. A source that is too far away adds nothing to the result in the original either, so
 * skipping it gives the same number. The reach check uses a slightly larger radius than Sodium Dynamic Lights, so
 * rounding can never drop a source that counts.
 *
 * Built on the render thread inside a RenderPhase, where the positions do not change, or by a chunk builder thread
 * for the current phase. All fields are final, so a published index can be read by any thread. The neighbourhood
 * memo is passed in per thread.
 */
final class DynamicLightIndex {

    final DynamicLightSource[] owner;
    final int phase;

    private final long[] keys;
    private final int[] starts;
    private final int[] counts;
    private final boolean[] used;
    private final int mask;
    private final DynamicLightSource[] grouped;
    private final double[] gx;
    private final double[] gy;
    private final double[] gz;
    /** Sources with a position that is not a finite number. Always asked, exactly like the original would. */
    private final DynamicLightSource[] loose;
    private final long id;

    /**
     * Candidate lists per neighbourhood (the up to 2x2x2 sections around a lookup): indexes into grouped. Lookups of
     * one block entity, its neighbours and the shadow pass, or of one chunk section being built, hit the same few
     * neighbourhoods, so the section lists are merged once instead of for every lookup. Direct mapped. An entry
     * belongs to the index with the same id and the very same neighbourhood, compared exactly. A Memo is only ever
     * used by one thread: the render thread has its own, every chunk builder thread gets its own.
     */
    static final class Memo {
        private static final int SIZE = 4096;
        private final long[] owner = new long[SIZE];
        private final int[] mx = new int[SIZE];
        private final int[] my = new int[SIZE];
        private final int[] mz = new int[SIZE];
        private final int[] span = new int[SIZE];
        private final int[][] lists = new int[SIZE][];
    }

    /** Unique per index, also when chunk builder threads build indexes at the same time. Never wraps. */
    private static final java.util.concurrent.atomic.AtomicLong NEXT_ID = new java.util.concurrent.atomic.AtomicLong(1);

    private DynamicLightIndex(DynamicLightSource[] owner, int phase, long[] keys, int[] starts, int[] counts,
            boolean[] used, DynamicLightSource[] grouped, double[] gx, double[] gy, double[] gz,
            DynamicLightSource[] loose) {
        this.owner = owner;
        this.phase = phase;
        this.keys = keys;
        this.starts = starts;
        this.counts = counts;
        this.used = used;
        this.mask = keys.length - 1;
        this.grouped = grouped;
        this.gx = gx;
        this.gy = gy;
        this.gz = gz;
        this.loose = loose;
        this.id = NEXT_ID.getAndIncrement();
    }

    static int section(double coordinate) {
        return ((int) Math.floor(coordinate)) >> 4;
    }

    /**
     * Packs a section position into a key. Two far apart sections can share a key, then both land in one bucket and
     * are asked together. That only costs time, never changes the result, because the real distance is checked.
     */
    static long key(int sx, int sy, int sz) {
        return (((long) sx & 0x3FFFFFL) << 42) | (((long) sy & 0xFFFFFL) << 22) | ((long) sz & 0x3FFFFFL);
    }

    private static int mix(long key) {
        long h = key * 0x9E3779B97F4A7C15L;
        return (int) (h ^ (h >>> 32));
    }

    private int slot(long key) {
        int i = mix(key) & mask;
        while (used[i]) {
            if (keys[i] == key) {
                return i;
            }
            i = (i + 1) & mask;
        }
        return -1;
    }

    static DynamicLightIndex build(DynamicLightSource[] sources, int phase) {
        int n = sources.length;
        int cap = 16;
        while (cap < n * 2) {
            cap <<= 1;
        }
        int m = cap - 1;
        long[] keys = new long[cap];
        int[] counts = new int[cap];
        boolean[] used = new boolean[cap];
        int[] slotOf = new int[n];
        double[] xs = new double[n];
        double[] ys = new double[n];
        double[] zs = new double[n];
        int looseCount = 0;

        for (int i = 0; i < n; i++) {
            DynamicLightSource s = sources[i];
            double x = s.sdl$getDynamicLightX();
            double y = s.sdl$getDynamicLightY();
            double z = s.sdl$getDynamicLightZ();
            if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) {
                slotOf[i] = -1;
                looseCount++;
                continue;
            }
            xs[i] = x;
            ys[i] = y;
            zs[i] = z;
            long key = key(section(x), section(y), section(z));
            int j = mix(key) & m;
            while (used[j] && keys[j] != key) {
                j = (j + 1) & m;
            }
            if (!used[j]) {
                used[j] = true;
                keys[j] = key;
            }
            counts[j]++;
            slotOf[i] = j;
        }

        int[] starts = new int[cap];
        int running = 0;
        for (int j = 0; j < cap; j++) {
            if (used[j]) {
                starts[j] = running;
                running += counts[j];
            }
        }
        DynamicLightSource[] grouped = new DynamicLightSource[running];
        double[] gx = new double[running];
        double[] gy = new double[running];
        double[] gz = new double[running];
        DynamicLightSource[] loose = new DynamicLightSource[looseCount];
        int[] fill = starts.clone();
        int l = 0;
        for (int i = 0; i < n; i++) {
            int j = slotOf[i];
            if (j < 0) {
                loose[l++] = sources[i];
            } else {
                int k = fill[j]++;
                grouped[k] = sources[i];
                gx[k] = xs[i];
                gy[k] = ys[i];
                gz[k] = zs[i];
            }
        }
        return new DynamicLightIndex(sources, phase, keys, starts, counts, used, grouped, gx, gy, gz, loose);
    }

    /**
     * Unclamped maximum over all sources within reach, like the loop in getDynamicLightLevel.
     *
     * @param margin reach of a light source in blocks plus a small safety margin
     */
    double query(BlockPos pos, double margin, Memo memo) {
        int px = pos.getX();
        int py = pos.getY();
        int pz = pos.getZ();
        double cx = px + 0.5;
        double cy = py + 0.5;
        double cz = pz + 0.5;
        int x0 = section(cx - margin);
        int x1 = section(cx + margin);
        int y0 = section(cy - margin);
        int y1 = section(cy + margin);
        int z0 = section(cz - margin);
        int z1 = section(cz + margin);
        int[] candidates;
        if (x1 - x0 <= 1 && y1 - y0 <= 1 && z1 - z0 <= 1) {
            int span = ((x1 - x0) << 2) | ((y1 - y0) << 1) | (z1 - z0);
            int m = mix(key(x0, y0, z0) * 31 + span + id * 0x632BE59BD9B4E019L) & (Memo.SIZE - 1);
            candidates = memo.lists[m];
            if (candidates == null || memo.owner[m] != id || memo.mx[m] != x0 || memo.my[m] != y0 || memo.mz[m] != z0
                    || memo.span[m] != span) {
                candidates = collect(x0, x1, y0, y1, z0, z1);
                memo.lists[m] = candidates;
                memo.owner[m] = id;
                memo.mx[m] = x0;
                memo.my[m] = y0;
                memo.mz[m] = z0;
                memo.span[m] = span;
            }
        } else {
            candidates = collect(x0, x1, y0, y1, z0, z1);
        }
        double limit = margin * margin;
        double result = 0.0;
        for (int c = 0; c < candidates.length; c++) {
            int i = candidates[c];
            // Same distance as in maxDynamicLightLevel, with the position of this phase.
            double dx = px - gx[i] + 0.5;
            double dy = py - gy[i] + 0.5;
            double dz = pz - gz[i] + 0.5;
            if (dx * dx + dy * dy + dz * dz <= limit) {
                result = SodiumDynamicLights.maxDynamicLightLevel(pos, grouped[i], result);
            }
        }
        for (int i = 0; i < loose.length; i++) {
            result = SodiumDynamicLights.maxDynamicLightLevel(pos, loose[i], result);
        }
        return result;
    }

    /** Indexes (into grouped) of all sources of the sections in the given range. */
    private int[] collect(int x0, int x1, int y0, int y1, int z0, int z1) {
        int total = 0;
        for (int sx = x0; sx <= x1; sx++) {
            for (int sy = y0; sy <= y1; sy++) {
                for (int sz = z0; sz <= z1; sz++) {
                    int j = slot(key(sx, sy, sz));
                    if (j >= 0) {
                        total += counts[j];
                    }
                }
            }
        }
        int[] out = new int[total];
        int k = 0;
        for (int sx = x0; sx <= x1; sx++) {
            for (int sy = y0; sy <= y1; sy++) {
                for (int sz = z0; sz <= z1; sz++) {
                    int j = slot(key(sx, sy, sz));
                    if (j >= 0) {
                        for (int i = starts[j], end = starts[j] + counts[j]; i < end; i++) {
                            out[k++] = i;
                        }
                    }
                }
            }
        }
        return out;
    }
}
