// © 2026 DefinitivTim
package de.definitivtim.greasedgears.accessories;

import de.definitivtim.greasedgears.HookStatus;
import de.definitivtim.greasedgears.config.PerfConfig;
import de.definitivtim.greasedgears.scope.Scopes;
import io.wispforest.accessories.menu.ArmorSlotTypes;
import java.util.IdentityHashMap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Switch accessoriesCosmeticLookupCache (client, default on), 0.11.1.
 *
 * While armor is drawn, Accessories looks up the cosmetic replacement of every armor slot (capability, slot reference,
 * container, visibility, cosmetic item, client option). Inside one frame the answer per entity and slot is now looked
 * up once with Accessories' own method; the shadow pass, the main pass and every armor layer share it.
 *
 * Only used on the client thread inside a game frame or (0.11.2) a client tick, emptied at the start of every span.
 * Equipment changes, visibility toggles and option changes are all handled between frames, so the next frame sees them
 * at once. Not a per-tick cache on purpose: a tick spans several frames, a change would otherwise only show at the next
 * tick.
 */
public final class CosmeticFrameCache {
    private CosmeticFrameCache() {}

    private static final Object NONE = new Object();
    private static final int MAX_ENTITIES = 512;

    private static final IdentityHashMap<LivingEntity, Object[]> COSMETIC = new IdentityHashMap<>();
    private static int cosmeticFrame = -1;
    private static boolean cosmeticOn;
    private static boolean computing;

    /** True if a cosmetic lookup may be answered from the cache right now. Opens a new frame span if needed. */
    public static boolean cosmeticActive() {
        if (computing || !Scopes.inSpanOnClientThread()) {
            return false;
        }
        int frame = Scopes.spanId;
        if (frame != cosmeticFrame) {
            COSMETIC.clear();
            cosmeticFrame = frame;
            boolean on;
            try {
                on = HookStatus.cosmeticLookupComplete && PerfConfig.accessoriesCosmeticLookupCache();
            } catch (Throwable t) {
                on = false;
            }
            cosmeticOn = on;
        }
        return cosmeticOn;
    }

    /**
     * The cosmetic stack for this entity and slot in this frame; computes it with Accessories' own method on the first
     * ask. Only called when cosmeticActive() was true.
     */
    public static ItemStack cosmetic(LivingEntity entity, EquipmentSlot slot) {
        Object[] row = COSMETIC.get(entity);
        int i = slot.ordinal();
        if (row != null && i < row.length && row[i] != null) {
            Object v = row[i];
            return v == NONE ? null : (ItemStack) v;
        }
        ItemStack v;
        computing = true;
        try {
            v = ArmorSlotTypes.getAlternativeStack(entity, slot);
        } finally {
            computing = false;
        }
        if (row == null) {
            if (COSMETIC.size() >= MAX_ENTITIES) {
                return v;
            }
            row = new Object[EquipmentSlot.values().length];
            COSMETIC.put(entity, row);
        }
        if (i < row.length) {
            row[i] = v == null ? NONE : v;
        }
        return v;
    }
}
