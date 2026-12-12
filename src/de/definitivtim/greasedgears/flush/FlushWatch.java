// © 2026 DefinitivTim
package de.definitivtim.greasedgears.flush;

import de.definitivtim.greasedgears.HookStatus;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;

/**
 * Finds out whether a watched event handler really drew something into Minecraft's main buffer source.
 *
 * Several mods draw into the main buffer source in a render stage event and then call endBatch() on it. With Iris that
 * flush draws everything buffered so far as a pass of its own. If the handler drew nothing, the flush only draws
 * content of others earlier than without that mod, and the guard may skip it: the content is drawn at the next regular
 * flush of Iris or Minecraft.
 *
 * 0.9.2: "drew something" means bytes were written. Asking for a buffer is not enough: Simulated Coasters 0.1.6 asks
 * for a solid buffer at the start of its coupling renderer in every frame, before it checks whether there is any
 * coupling at all (CoasterCartTrainCouplingRenderer.render). Iris adds getUsedSize() to Minecraft's BufferSource and
 * has it on its own FullyBufferedMultiBufferSource (interface MemoryTrackingBuffer): the bytes written into all
 * buffers. The watch reads it at the start of the handler and at the flush. Equal means nothing was written.
 *
 * Without Iris there is no byte count. Then the old rule of 0.9.1 applies: skip only if nothing asked for a buffer
 * (reported by the getBuffer hooks). That is stricter, so without Iris the Coasters flush usually stays. Without Iris
 * that flush is cheap.
 *
 * 0.11.2: with Iris the bytes are no longer summed up over all buffer segments (getUsedSize walked every segment twice
 * per handler call). Instead the BufferBuilders that Iris hands out while a watch is open are noted with their vertex
 * count, the same way as for the generic flush guard; "nothing written" means no noted builder got a vertex. The byte
 * count is only used if that hook is missing.
 *
 * In both cases the buffer source must be exactly Minecraft's BufferSource or Iris' FullyBufferedMultiBufferSource,
 * any other buffer source (for example Iris' unflushable wrapper) always flushes.
 *
 * Render thread only, so plain fields are enough. Watches do not nest: the handlers run one after another.
 */
public final class FlushWatch {
    private FlushWatch() {}

    static final String IRIS_BUFFER_SOURCE = "net.irisshaders.batchedentityrendering.impl.FullyBufferedMultiBufferSource";
    static final String IRIS_MEMORY_TRACKING = "net.irisshaders.batchedentityrendering.impl.MemoryTrackingBuffer";

    public static boolean watching;
    private static boolean touched;
    private static MultiBufferSource.BufferSource startSource;
    private static long startBytes = -1;

    // getUsedSize per class, looked up once. Two classes at most in practice.
    private static Class<?> sizeClassA, sizeClassB;
    private static MethodHandle sizeA, sizeB;

    // Builders handed out by Iris while the watch is open, with their vertex count at that moment (0.11.2).
    private static final int MAX_TRACKED = 32;
    private static final Object[] builders = new Object[MAX_TRACKED];
    private static final int[] startCounts = new int[MAX_TRACKED];
    private static int tracked;
    private static boolean unknownWrite;
    private static boolean counting;

    /** Result of the last maySkip, for the debug log. */
    static String lastReason = "";

    /** Called at the start of getBuffer. Must stay cheap: it runs for every buffer request of the game. */
    public static void onGetBuffer() {
        if (watching) {
            touched = true;
        }
    }

    /** End of getBuffer of Iris' buffer source while a watch is open (0.11.2). */
    public static void onBuffer(Object consumer) {
        if (!(consumer instanceof VertexCount)) {
            unknownWrite = true;
            return;
        }
        for (int i = 0; i < tracked; i++) {
            if (builders[i] == consumer) {
                return;
            }
        }
        if (tracked == MAX_TRACKED) {
            unknownWrite = true;
            return;
        }
        builders[tracked] = consumer;
        startCounts[tracked] = ((VertexCount) consumer).greasedgears$vertexCount();
        tracked++;
    }

    private static void clearTracking() {
        for (int i = 0; i < tracked; i++) {
            builders[i] = null;
        }
        tracked = 0;
        unknownWrite = false;
    }

    /** Start of a watched handler. */
    public static void begin() {
        touched = false;
        watching = true;
        startSource = null;
        startBytes = -1;
        clearTracking();
        // With the vertex count hooks in place nothing needs to be read here.
        counting = HookStatus.genericFlushComplete && HookStatus.vertexCountReady;
        if (counting) {
            return;
        }
        try {
            Minecraft mc = Minecraft.getInstance();
            MultiBufferSource.BufferSource source = mc == null || mc.renderBuffers() == null ? null : mc.renderBuffers().bufferSource();
            if (source != null && watchedClass(source)) {
                startBytes = usedBytes(source);
                startSource = startBytes >= 0 ? source : null;
            }
        } catch (Throwable t) {
            startSource = null;
            startBytes = -1;
        }
    }

    /** End of a watched handler, also on early returns. */
    public static void end() {
        watching = false;
        startSource = null;
        clearTracking();
    }

    /** True if something asked for a buffer since begin(). */
    public static boolean touched() {
        return touched;
    }

    private static boolean watchedClass(MultiBufferSource.BufferSource source) {
        Class<?> c = source.getClass();
        return c == MultiBufferSource.BufferSource.class || IRIS_BUFFER_SOURCE.equals(c.getName());
    }

    /** True if requests to this buffer source are reported by a confirmed getBuffer hook. */
    static boolean requestsWatched(MultiBufferSource.BufferSource source) {
        if (source == null) {
            return false;
        }
        Class<?> c = source.getClass();
        if (c == MultiBufferSource.BufferSource.class) {
            return HookStatus.bufferWatchVanilla;
        }
        return HookStatus.bufferWatchIris && IRIS_BUFFER_SOURCE.equals(c.getName());
    }

    /** Bytes written into all buffers of this buffer source, or -1 if unknown (no Iris). */
    static long usedBytes(MultiBufferSource.BufferSource source) {
        try {
            MethodHandle h = sizeHandle(source.getClass());
            return h == null ? -1 : (long) h.invoke(source);
        } catch (Throwable t) {
            return -1;
        }
    }

    private static MethodHandle sizeHandle(Class<?> c) {
        if (c == sizeClassA) {
            return sizeA;
        }
        if (c == sizeClassB) {
            return sizeB;
        }
        MethodHandle h = null;
        if (implementsByName(c, IRIS_MEMORY_TRACKING)) {
            try {
                h = MethodHandles.publicLookup().findVirtual(c, "getUsedSize", MethodType.methodType(long.class));
            } catch (Throwable t) {
                h = null;
            }
        }
        if (sizeClassA == null) {
            sizeClassA = c;
            sizeA = h;
        } else {
            sizeClassB = c;
            sizeB = h;
        }
        return h;
    }

    private static boolean implementsByName(Class<?> c, String name) {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) {
            for (Class<?> i : k.getInterfaces()) {
                if (name.equals(i.getName())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * End of the watched part, at the flush. Returns true if the flush may be skipped. Sets lastReason.
     */
    public static boolean maySkip(MultiBufferSource.BufferSource source, boolean switchOn) {
        boolean skip;
        try {
            skip = decide(source, switchOn);
        } catch (Throwable t) {
            lastReason = "error: " + t;
            skip = false;
        }
        watching = false;
        startSource = null;
        clearTracking();
        return skip;
    }

    private static boolean decide(MultiBufferSource.BufferSource source, boolean switchOn) {
        if (!switchOn) {
            lastReason = "switch off or hooks missing";
            return false;
        }
        if (source == null || !watchedClass(source)) {
            lastReason = "buffer source " + (source == null ? "null" : source.getClass().getName()) + " is not watched";
            return false;
        }
        if (counting && IRIS_BUFFER_SOURCE.equals(source.getClass().getName())) {
            if (unknownWrite) {
                lastReason = "a buffer that cannot be counted was handed out";
                return false;
            }
            for (int i = 0; i < tracked; i++) {
                int now = ((VertexCount) builders[i]).greasedgears$vertexCount();
                if (now != startCounts[i]) {
                    lastReason = "drew " + (now - startCounts[i]) + " vertices";
                    return false;
                }
            }
            lastReason = tracked == 0 ? "nothing requested" : "nothing written (a buffer was requested but stayed empty)";
            return true;
        }
        if (startSource == source && startBytes >= 0) {
            long now = usedBytes(source);
            if (now < 0) {
                lastReason = "byte count not readable at the flush";
                return false;
            }
            if (now == startBytes) {
                lastReason = touched ? "nothing written (a buffer was requested but stayed empty)" : "nothing written";
                return true;
            }
            lastReason = "drew " + Math.abs(now - startBytes) + " bytes";
            return false;
        }
        // No byte count (no Iris): only skip if nothing asked for a buffer.
        if (!requestsWatched(source)) {
            lastReason = "no byte count and getBuffer of " + source.getClass().getName() + " is not hooked";
            return false;
        }
        if (touched) {
            lastReason = "no byte count (no Iris), a buffer was requested";
            return false;
        }
        lastReason = "nothing requested";
        return true;
    }
}
