package net.minecraft.client.particle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
public abstract class TextureSheetParticle extends Particle {
    protected TextureAtlasSprite sprite;
    protected TextureSheetParticle(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) { super(level); }
    protected void setSprite(TextureAtlasSprite sprite) {}
}
