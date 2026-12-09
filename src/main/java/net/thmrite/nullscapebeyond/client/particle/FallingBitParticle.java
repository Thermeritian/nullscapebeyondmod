package net.thmrite.nullscapebeyond.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/** A petal / piece of cloth: bursts out, spins, drifts down and fades. Picks a random one of the particle's sprites. */
public class FallingBitParticle extends TextureSheetParticle {
    private float spin;

    protected FallingBitParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz,
                                 SpriteSet sprites, float gravity, float size) {
        super(level, x, y, z);
        this.pickSprite(sprites);
        this.setParticleSpeed(vx, vy, vz);
        this.gravity = gravity;
        this.friction = 0.94f;
        this.hasPhysics = true;
        this.quadSize = size * (0.8f + this.random.nextFloat() * 0.6f);
        this.lifetime = 35 + this.random.nextInt(30);
        this.roll = this.random.nextFloat() * ((float) Math.PI * 2f);
        this.oRoll = this.roll;
        this.spin = (this.random.nextFloat() - 0.5f) * 0.3f;
    }

    @Override
    public void tick() {
        this.oRoll = this.roll;
        this.roll += this.spin;
        super.tick();
        if (this.onGround) this.spin = 0f;
        int fade = 10;
        if (this.age > this.lifetime - fade) this.alpha = Math.max(0f, (this.lifetime - this.age) / (float) fade);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;
        private final float gravity, size;

        public Provider(SpriteSet sprites, float gravity, float size) {
            this.sprites = sprites;
            this.gravity = gravity;
            this.size = size;
        }

        @Override
        public FallingBitParticle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                                 double vx, double vy, double vz) {
            return new FallingBitParticle(level, x, y, z, vx, vy, vz, sprites, gravity, size);
        }
    }
}
