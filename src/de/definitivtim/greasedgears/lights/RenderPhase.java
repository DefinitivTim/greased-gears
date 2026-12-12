// © 2026 DefinitivTim
package de.definitivtim.greasedgears.lights;

import de.definitivtim.greasedgears.config.PerfConfig;

/**
 * Marks the stretches on the render thread in which no dynamic light source moves or changes its brightness:
 * one rendered frame (GameRenderer.render, with the shadow pass and the main pass) and the particle tick
 * (ParticleEngine.tick, where particle_core updates particle light). Entities, Create contraptions and Sable
 * sub-levels update their light positions only in the client tick, outside these stretches.
 *
 * Inside such a phase the spatial index and the frame cache may be used. Outside of it, and on every other thread
 * (Sodium chunk builders), lookups use the plain snapshot as in 0.7.
 *
 * The render thread is recognised by identity with the thread that runs GameRenderer.render. That is the same
 * thread RenderSystem.isOnRenderThread() checks for, without a call into RenderSystem per lookup.
 *
 * Only the render thread writes here. Other threads only read, and for them inPhase() is always false. The phase
 * counter is volatile because the chunk builder threads compare it with the phase of the shared index.
 */
public final class RenderPhase {
    private RenderPhase() {}

    private static Thread renderThread;
    private static boolean active;
    /** Read by the chunk builder threads to see whether a shared index is from the current phase. */
    private static volatile int phase;

    private static boolean spatialIndex = true;
    private static boolean frameCache = true;
    private static boolean verify;
    private static volatile boolean chunkBuilderIndex = true;

    public static void begin() {
        renderThread = Thread.currentThread();
        phase++;
        active = true;
        // Switches are read once per phase, so a lookup does not have to read the config.
        spatialIndex = PerfConfig.lightsSpatialIndex();
        frameCache = PerfConfig.lightsFrameCache();
        verify = PerfConfig.lightsVerify();
        chunkBuilderIndex = PerfConfig.lightsChunkBuilderIndex();
    }

    public static void end() {
        active = false;
    }

    /** True on the render thread inside a frame or the particle tick. */
    public static boolean inPhase() {
        return active && Thread.currentThread() == renderThread;
    }

    public static boolean onRenderThread() {
        Thread t = renderThread;
        return t != null && Thread.currentThread() == t;
    }

    public static int phase() {
        return phase;
    }

    public static boolean spatialIndex() {
        return spatialIndex;
    }

    public static boolean frameCache() {
        return frameCache;
    }

    public static boolean verify() {
        return verify;
    }

    public static boolean chunkBuilderIndex() {
        return chunkBuilderIndex;
    }
}
