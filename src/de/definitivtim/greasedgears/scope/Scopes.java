// © 2026 DefinitivTim
package de.definitivtim.greasedgears.scope;

import de.definitivtim.greasedgears.HookStatus;
import de.definitivtim.greasedgears.Log;
import de.definitivtim.greasedgears.config.PerfConfig;

/**
 * Where the render thread currently is: inside a game frame (GameRenderer.render), inside the world part of it
 * (GameRenderer.renderLevel) or inside a client tick (ClientTickEvent Pre to Post). The caches of 0.11.1 only live
 * inside one of these spans and are emptied at its start, so they can never outlive a change: packets, input and
 * config screens are handled between frames and between ticks, never inside them.
 *
 * The switches are read once per span and kept in plain fields, because the guarded calls run thousands of times
 * per frame.
 */
public final class Scopes {
    private Scopes() {}

    // ---- frame ----
    private static volatile Thread renderThread;
    private static boolean inFrame;
    /** Counts frames; a cache entry from another frame is invalid. */
    public static int frameId;

    // ---- world part of the frame ----
    private static int levelDepth;
    /** True while the world is drawn and fancyMenuPoseStackGuard is on. Read from any thread, written by the render thread. */
    public static boolean fancyMenuSkip;

    // ---- client tick ----
    private static volatile Thread tickThread;
    private static boolean inTick;
    public static int tickId;

    // ---- span = a frame or a client tick (0.11.2) ----
    /** Counts frames and ticks together; a cache entry from another span is invalid. */
    public static int spanId;

    public static void frameStart() {
        renderThread = Thread.currentThread();
        inFrame = true;
        frameId++;
        spanId++;
        // A frame start can never be inside renderLevel: repairs the count if renderLevel threw.
        levelDepth = 0;
        fancyMenuSkip = false;
    }

    public static void frameEnd() {
        inFrame = false;
        spanId++;
        levelDepth = 0;
        fancyMenuSkip = false;
    }

    /** True on the render thread between the start and the end of GameRenderer.render. */
    public static boolean inFrameOnRenderThread() {
        return inFrame && HookStatus.frameHooksComplete && Thread.currentThread() == renderThread;
    }

    /**
     * True on the client thread inside a frame or a client tick (0.11.2). Packets, input and screens are handled between
     * these spans, so nothing they change can change inside one.
     */
    public static boolean inSpanOnClientThread() {
        Thread t = Thread.currentThread();
        return (inTick && t == tickThread) || (inFrame && HookStatus.frameHooksComplete && t == renderThread);
    }

    public static void levelStart() {
        levelDepth++;
        boolean on;
        try {
            on = HookStatus.levelHooksComplete && PerfConfig.fancyMenuPoseStackGuard();
        } catch (Throwable t) {
            on = false;
        }
        fancyMenuSkip = on;
    }

    public static void levelEnd() {
        if (levelDepth > 0) {
            levelDepth--;
        }
        if (levelDepth == 0) {
            fancyMenuSkip = false;
        }
    }

    public static void tickStart() {
        // Ticks run between frames. Repairs the frame span if a frame ended with an error.
        inFrame = false;
        tickThread = Thread.currentThread();
        inTick = true;
        tickId++;
        spanId++;
    }

    public static void tickEnd() {
        inTick = false;
        // The tick span is over: nothing cached in it may be used before the next span starts.
        spanId++;
    }

    /** True on the client thread between ClientTickEvent.Pre and ClientTickEvent.Post. */
    public static boolean inTickOnClientThread() {
        return inTick && Thread.currentThread() == tickThread;
    }

    static void warn(String line) {
        try {
            Log.warn(line);
        } catch (Throwable ignored) {
            // logging must never break the game
        }
    }
}
