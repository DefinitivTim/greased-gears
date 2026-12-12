// © 2026 DefinitivTim
package de.definitivtim.greasedgears.backpacks;

import de.definitivtim.greasedgears.Log;
import de.definitivtim.greasedgears.config.PerfConfig;
import de.definitivtim.greasedgears.lights.RenderPhase;
import java.lang.ref.WeakReference;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackRenderInfo;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;

/**
 * Sophisticated Backpacks 3.26.23 builds a new BackpackRenderInfo for every rendered backpack, twice per frame
 * (item model and item renderer), and each time parses the render data again (RenderInfo.deserialize).
 *
 * All of that render data (upgrades, tanks, battery, display item) comes from one data component,
 * sophisticatedcore:render_info_tag (a CustomData). Components are immutable: a change puts a new object into the
 * stack. So a result stays valid as long as the same stack still holds the very same component object, in the same
 * level (the upgrade items are read with that level's registries).
 *
 * Only the three render calls use this cache, only on the render thread. They only read the result.
 * Stacks without the component (old backpacks that are migrated on first read) are never cached.
 *
 * Memory: a fixed ring of 32 entries. The stack is held weakly, the result holds its stack itself, so the ring
 * size is the bound: at most 32 backpack stacks are kept alive by this cache.
 */
public final class BackpackRenderInfoCache {
    private BackpackRenderInfoCache() {}

    private static final int SIZE = 32;
    private static final WeakReference<?>[] STACKS = new WeakReference<?>[SIZE];
    private static final Object[] COMPONENTS = new Object[SIZE];
    private static final Object[] LEVELS = new Object[SIZE];
    private static final Object[] INFOS = new Object[SIZE];
    private static int next;
    private static boolean announced;

    public static BackpackRenderInfo get(ItemStack stack) {
        if (stack == null || !RenderPhase.onRenderThread() || !PerfConfig.backpackRenderInfoCache()) {
            return BackpackRenderInfo.fromPhysicalStack(stack);
        }
        Object component = stack.get(ModCoreDataComponents.RENDER_INFO_TAG);
        if (component == null) {
            return BackpackRenderInfo.fromPhysicalStack(stack);
        }
        Minecraft mc = Minecraft.getInstance();
        Object level = mc == null ? null : mc.level;
        for (int k = 0; k < SIZE; k++) {
            int i = (next - 1 - k) & (SIZE - 1);
            WeakReference<?> ref = STACKS[i];
            if (ref != null && ref.get() == stack && COMPONENTS[i] == component && LEVELS[i] == level) {
                return (BackpackRenderInfo) INFOS[i];
            }
        }
        BackpackRenderInfo info = BackpackRenderInfo.fromPhysicalStack(stack);
        if (info != null && stack.get(ModCoreDataComponents.RENDER_INFO_TAG) == component) {
            int i = next;
            next = (next + 1) & (SIZE - 1);
            STACKS[i] = new WeakReference<>(stack);
            COMPONENTS[i] = component;
            LEVELS[i] = level;
            INFOS[i] = info;
            if (!announced) {
                announced = true;
                Log.info("[Greased Gears] backpack render info cache is active");
            }
        }
        return info;
    }
}
