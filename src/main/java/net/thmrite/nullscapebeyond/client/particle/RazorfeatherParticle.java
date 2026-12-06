package net.thmrite.nullscapebeyond.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/** A single drifting feather: bursts out in a random direction, then floats down spinning. */
public class RazorfeatherParticle extends TextureSheetParticle {
    private float spin;

    protected RazorfeatherParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, SpriteSet sprites) {
        super(level, x, y, z);
        this.pickSprite(sprites);
        this.xd = xd;
        this.yd = yd + 0.06D;
        this.zd = zd;
        this.lifetime = 50 + this.random.nextInt(30);
        this.gravity = 0.06F;
        this.friction = 0.9F;
        this.quadSize = 0.12F + this.random.nextFloat() * 0.06F;
        this.hasPhysics = true;
        this.roll = this.oRoll = this.random.nextFloat() * Mth.TWO_PI;
        this.spin = (this.random.nextFloat() - 0.5F) * 0.5F;
    }

    @Override
    public void tick() {
        super.tick();
        this.oRoll = this.roll;
        if (this.onGround) {
            this.spin = 0.0F;
        } else {
            this.roll += this.spin;
            this.xd += Math.sin(this.age * 0.35D) * 0.003D;   // flutter
            this.zd += Math.cos(this.age * 0.35D) * 0.003D;
        }
        this.alpha = Mth.clamp((this.lifetime - this.age) / 12.0F, 0.0F, 1.0F);
    }

    @Override
    public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        public Provider(SpriteSet sprites) { this.sprites = sprites; }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
            return new RazorfeatherParticle(level, x, y, z, xd, yd, zd, sprites);
        }
    }
}
