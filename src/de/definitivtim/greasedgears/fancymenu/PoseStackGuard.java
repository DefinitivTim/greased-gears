// © 2026 DefinitivTim
package de.definitivtim.greasedgears.fancymenu;

import de.definitivtim.greasedgears.scope.Scopes;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Switch fancyMenuPoseStackGuard (client, default on), 0.11.1.
 *
 * FancyMenu 3.x hooks into every pushPose, popPose, translate, scale and mulPose of every PoseStack and then writes the
 * current values into three thread locals ("active render translation, scale and rotation"). They are read only by
 * FancyMenu's GUI code (scissor, blur, smooth shapes, tooltips), and they are reset whenever a GuiGraphics is created,
 * which happens after the world part of a frame. While the world is drawn the written values are therefore never read,
 * yet the world part does by far the most pose operations.
 *
 * While GameRenderer.renderLevel runs, the three writes go to a private dummy object instead of the thread locals
 * (translation, rotation) or are left out (scale). FancyMenu's own per-PoseStack bookkeeping (push and pop of its
 * stacks) is not touched, so the GUI after the world sees exactly the same values as before.
 */
public final class PoseStackGuard {
    private PoseStackGuard() {}

    private static final String TRANSLATION_STATE = "de.keksuccino.fancymenu.util.rendering.RenderTranslationUtil$TranslationState";
    private static final String ROTATION_STATE = "de.keksuccino.fancymenu.util.rendering.RenderRotationUtil$RotationState";

    private static Object dummyTranslation, dummyRotation;
    private static boolean failedTranslation, failedRotation;

    /** Replaces ThreadLocal.get() in setActiveRenderTranslation_FancyMenu. */
    public static Object translation(ThreadLocal<?> local) {
        if (Scopes.fancyMenuSkip && !failedTranslation) {
            Object d = dummyTranslation;
            if (d == null) {
                d = dummyTranslation = create(TRANSLATION_STATE);
                failedTranslation = d == null;
            }
            if (d != null) {
                return d;
            }
        }
        return local.get();
    }

    /** Replaces ThreadLocal.get() in setActiveRenderRotation_FancyMenu. */
    public static Object rotation(ThreadLocal<?> local) {
        if (Scopes.fancyMenuSkip && !failedRotation) {
            Object d = dummyRotation;
            if (d == null) {
                d = dummyRotation = create(ROTATION_STATE);
                failedRotation = d == null;
            }
            if (d != null) {
                return d;
            }
        }
        return local.get();
    }

    /** Replaces ThreadLocal.set(Float) in setActiveRenderScale_FancyMenu. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void scale(ThreadLocal local, Object value) {
        if (Scopes.fancyMenuSkip) {
            return;
        }
        local.set(value);
    }

    /** One instance of FancyMenu's state class through its public constructor, or null. Several threads may race here, harmless. */
    private static Object create(String className) {
        try {
            Class<?> c = Class.forName(className, true, PoseStackGuard.class.getClassLoader());
            MethodHandle h = MethodHandles.publicLookup().findConstructor(c, MethodType.methodType(void.class));
            return h.invoke();
        } catch (Throwable t) {
            try {
                de.definitivtim.greasedgears.Log.info("[Greased Gears] FancyMenu state class " + className
                        + " could not be created, fancyMenuPoseStackGuard leaves this part as it is: " + t);
            } catch (Throwable ignored) {
                // logging must never break a pose operation
            }
            return null;
        }
    }
}
