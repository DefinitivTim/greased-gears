package net.minecraft.world.phys;
// Fields must not be compile-time constants, or javac inlines 0 instead of reading them (bug in 0.5.0 to 0.9.2).
public class Vec3 { public final double x, y, z; public Vec3(double x, double y, double z) { this.x = x; this.y = y; this.z = z; } }
