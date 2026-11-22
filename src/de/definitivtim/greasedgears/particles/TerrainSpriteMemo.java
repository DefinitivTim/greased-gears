// © 2026 DefinitivTim
package de.definitivtim.greasedgears.particles;

import de.definitivtim.greasedgears.Log;
import java.lang.ref.WeakReference;

/**
 * Remembers the last sprite a terrain particle looked up, for the same block state at the same position in the same
 * game tick of the same level. Breaking one block creates dozens of particles, and each of them asks for the
 * particle sprite of that block. With Continuity that question runs the connected texture logic, including block
 * lookups in the world. Within one tick the answer for one block is the same, so it is asked once.
 */
public final class TerrainSpriteMemo {
    private TerrainSpriteMemo() {}

    private record Entry(WeakReference<Object> level, Object state, long pos, long gameTime, Object sprite) {}

    private static volatile Entry last;
    private static volatile boolean announced;

    /** The remembered sprite, or null if the question is new. */
    public static Object lookup(Object level, Object state, long pos, long gameTime) {
        Entry e = last;
        if (e != null && e.pos == pos && e.gameTime == gameTime && e.state == state && e.level.get() == level) {
            return e.sprite;
        }
        return null;
    }

    public static void store(Object level, Object state, long pos, long gameTime, Object sprite) {
        Entry e = last;
        if (e != null && e.pos == pos && e.gameTime == gameTime && e.state == state && e.sprite == sprite
                && e.level.get() == level) {
            return;
        }
        last = new Entry(new WeakReference<>(level), state, pos, gameTime, sprite);
        if (!announced) {
            announced = true;
            Log.info("[Greased Gears] terrain particle sprite memo is active");
        }
    }
}
