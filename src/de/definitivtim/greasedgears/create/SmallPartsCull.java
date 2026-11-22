// © 2026 DefinitivTim
package de.definitivtim.greasedgears.create;

import de.definitivtim.greasedgears.Log;
import de.definitivtim.greasedgears.config.PerfConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Optional distance limit for the small parts of Create machines: items on belts, depots, saws, in crafters and
 * deployers, and filter slots. The machine itself is always drawn.
 *
 * Only block entities of the real client world are limited. Contraptions use their own render world with local
 * positions, and vehicles (Sable sub-levels) keep their blocks in a plot far away from where they are shown, so both
 * are left alone: a distance of 256 blocks or more is treated as "position is not a world position".
 */
public final class SmallPartsCull {
    private SmallPartsCull() {}

    private static final double NOT_A_WORLD_POSITION = 256.0 * 256.0;
    private static volatile boolean announced;
    private static volatile boolean failed;

    public static boolean skip(Object blockEntity, int kind) {
        if (failed || !PerfConfig.smallParts(kind)) {
            return false;
        }
        try {
            if (!(blockEntity instanceof BlockEntity)) {
                return false;
            }
            BlockEntity be = (BlockEntity) blockEntity;
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.level == null || be.getLevel() != mc.level) {
                return false;
            }
            Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
            BlockPos pos = be.getBlockPos();
            double dx = pos.getX() + 0.5 - camera.x;
            double dy = pos.getY() + 0.5 - camera.y;
            double dz = pos.getZ() + 0.5 - camera.z;
            double distSq = dx * dx + dy * dy + dz * dz;
            double limit = PerfConfig.smallPartsDistance();
            boolean skip = distSq > limit * limit && distSq < NOT_A_WORLD_POSITION;
            if (skip && !announced) {
                announced = true;
                Log.info("[Greased Gears] Create small parts distance limit is active");
            }
            return skip;
        } catch (Throwable t) {
            failed = true;
            Log.info("[Greased Gears] Create small parts distance limit disabled: " + t);
            return false;
        }
    }
}
