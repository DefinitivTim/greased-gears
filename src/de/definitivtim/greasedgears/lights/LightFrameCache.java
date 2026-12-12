// © 2026 DefinitivTim
package de.definitivtim.greasedgears.lights;

import java.util.Arrays;

/**
 * Dynamic light per block position for one RenderPhase. In a frame with shaders the same block entities ask in the
 * shadow pass and again in the main pass, both get the same answer.
 *
 * The key is the exact position that reaches getDynamicLightLevel, compared by x, y and z (no packing that could
 * fold two positions together). For a block entity on a Sable sub-level that is the world position Sable passes on.
 * Entries are dropped when a new phase starts or the set of light sources changes.
 *
 * Render thread only, no ThreadLocal. Fixed size, when it is three quarters full no new positions are added for
 * this phase.
 */
final class LightFrameCache {
    private LightFrameCache() {}

    private static final int CAPACITY = 1 << 16;
    private static final int MASK = CAPACITY - 1;
    private static final int LIMIT = CAPACITY * 3 / 4;

    private static final int[] XS = new int[CAPACITY];
    private static final int[] YS = new int[CAPACITY];
    private static final int[] ZS = new int[CAPACITY];
    private static final double[] VALUES = new double[CAPACITY];
    /** An entry is valid while its stamp equals the current stamp. A new phase only raises the stamp. */
    private static final int[] STAMPS = new int[CAPACITY];

    private static int stamp = 1;
    private static int size;
    private static Object owner;
    private static int phase = Integer.MIN_VALUE;

    static void sync(Object snapshot, int currentPhase) {
        if (snapshot == owner && currentPhase == phase) {
            return;
        }
        owner = snapshot;
        phase = currentPhase;
        size = 0;
        stamp++;
        if (stamp == 0) {
            Arrays.fill(STAMPS, 0);
            stamp = 1;
        }
    }

    private static int hash(int x, int y, int z) {
        int h = x * 0x45D9F3B ^ y * 0x119DE1F3 ^ z * 0x2C1B3C6D;
        return (h ^ (h >>> 16)) & MASK;
    }

    /** Remembered value, or NaN if this position was not asked yet in this phase. */
    static double get(int x, int y, int z) {
        int i = hash(x, y, z);
        while (STAMPS[i] == stamp) {
            if (XS[i] == x && YS[i] == y && ZS[i] == z) {
                return VALUES[i];
            }
            i = (i + 1) & MASK;
        }
        return Double.NaN;
    }

    static void put(int x, int y, int z, double value) {
        if (size >= LIMIT) {
            return;
        }
        int i = hash(x, y, z);
        while (STAMPS[i] == stamp) {
            if (XS[i] == x && YS[i] == y && ZS[i] == z) {
                VALUES[i] = value;
                return;
            }
            i = (i + 1) & MASK;
        }
        STAMPS[i] = stamp;
        XS[i] = x;
        YS[i] = y;
        ZS[i] = z;
        VALUES[i] = value;
        size++;
    }
}
