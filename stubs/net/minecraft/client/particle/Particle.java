package net.minecraft.client.particle;
public abstract class Particle {
    protected final net.minecraft.client.multiplayer.ClientLevel level;
    protected Particle(net.minecraft.client.multiplayer.ClientLevel level) { this.level = level; }
}
