// © 2026 DefinitivTim
package de.definitivtim.greasedgears.vista;

import de.definitivtim.greasedgears.HookStatus;
import de.definitivtim.greasedgears.Log;
import de.definitivtim.greasedgears.config.PerfConfig;
import dev.djefrey.colorwheel.engine.ClrwlMeshPool;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Part of the switch vistaFeedMeshReuse (0.11.1, no switch of its own).
 *
 * With a Vista live feed, Colorwheel deletes the draws of visuals that leave the view and creates them again when they
 * come back. When the last draw of a mesh goes, the mesh is released, Colorwheel removes it from its vertex buffer and
 * at the next flush uploads all meshes again (ClrwlMeshPool.uploadAll). Switching between the main view and a feed
 * camera does that over and over.
 *
 * While Vista was active in the last 10 seconds, the release of the last reference of a mesh is held back for 3
 * seconds. If a draw takes the mesh again in that time (the visual came back), the held reference is simply let go
 * and nothing was uploaded. Otherwise it is released after 3 seconds, exactly as Colorwheel would have done, only
 * later. Held meshes stay in the vertex buffer meanwhile; they are not drawn, because no draw refers to them.
 * When a mesh pool is deleted, everything held is released first.
 *
 * Render thread only.
 */
public final class MeshGrace {
    private MeshGrace() {}

    private static final long HOLD_NS = 3_000_000_000L;
    private static final long VISTA_RECENT_NS = 10_000_000_000L;
    private static final int MAX_HELD = 4096;

    private static final Map<ClrwlMeshPool.PooledMesh, Long> held = new IdentityHashMap<>();
    private static boolean logged;

    public static int heldNow() {
        return held.size();
    }

    /** Replaces PooledMesh.release() in the delete() of Colorwheel's draws. */
    public static void release(ClrwlMeshPool.PooledMesh mesh) {
        boolean hold;
        try {
            hold = mesh != null && !mesh.isDeleted() && mesh.referenceCount() == 1 && !held.containsKey(mesh)
                    && held.size() < MAX_HELD && HookStatus.meshGraceComplete && PerfConfig.vistaFeedMeshReuse()
                    && VistaViews.recentlyActive(VISTA_RECENT_NS);
        } catch (Throwable t) {
            hold = false;
        }
        if (!hold) {
            mesh.release();
            return;
        }
        // The draw gives up its reference, this class keeps it: reference count stays 1, nothing is deleted.
        held.put(mesh, System.nanoTime());
        VistaDebug.meshHeld++;
        if (!logged) {
            logged = true;
            try {
                Log.info("[Greased Gears] Vista feed mesh grace is active");
            } catch (Throwable ignored) {
                // logging must never break the frame
            }
        }
    }

    /** Head of ClrwlMeshPool.flush(): gives up held references that were taken again or whose time is up. */
    public static void expire() {
        if (held.isEmpty()) {
            return;
        }
        long now = System.nanoTime();
        boolean keepHolding;
        try {
            keepHolding = PerfConfig.vistaFeedMeshReuse();
        } catch (Throwable t) {
            keepHolding = false;
        }
        List<ClrwlMeshPool.PooledMesh> toRelease = null;
        for (Iterator<Map.Entry<ClrwlMeshPool.PooledMesh, Long>> it = held.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<ClrwlMeshPool.PooledMesh, Long> e = it.next();
            ClrwlMeshPool.PooledMesh mesh = e.getKey();
            if (mesh.isDeleted()) {
                it.remove();
                continue;
            }
            boolean reused = mesh.referenceCount() > 1;
            if (reused || !keepHolding || now - e.getValue() >= HOLD_NS) {
                it.remove();
                if (reused) {
                    VistaDebug.meshReused++;
                } else {
                    VistaDebug.meshExpired++;
                }
                if (toRelease == null) {
                    toRelease = new ArrayList<>();
                }
                toRelease.add(mesh);
            }
        }
        if (toRelease != null) {
            for (ClrwlMeshPool.PooledMesh mesh : toRelease) {
                safeRelease(mesh);
            }
        }
    }

    /** Head of ClrwlMeshPool.delete(): the pool goes away, give everything back first. */
    public static void releaseAll() {
        if (held.isEmpty()) {
            return;
        }
        List<ClrwlMeshPool.PooledMesh> all = new ArrayList<>(held.keySet());
        held.clear();
        for (ClrwlMeshPool.PooledMesh mesh : all) {
            if (!mesh.isDeleted()) {
                safeRelease(mesh);
            }
        }
    }

    private static void safeRelease(ClrwlMeshPool.PooledMesh mesh) {
        try {
            mesh.release();
        } catch (Throwable t) {
            try {
                Log.info("[Greased Gears] Vista feed mesh grace: release failed: " + t);
            } catch (Throwable ignored) {
                // logging must never break the frame
            }
        }
    }
}
