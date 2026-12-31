package com.never_albert.vampirismadditions.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.NotNull;

/**
 * 1:1 backport of Vampirism 2.0 SanguinareParticle.
 */
public class SanguinareParticle extends TextureSheetParticle {
    private static final RandomSource RANDOM = RandomSource.create();

    public SanguinareParticle(ClientLevel level, double x, double y, double z,
                              double xa, double ya, double za, SpriteSet sprites) {
        super(level, x, y, z, 0.5D - RANDOM.nextDouble(), ya, 0.5D - RANDOM.nextDouble());
        this.friction = 0.96F;
        this.gravity = -0.1F;
        this.speedUpWhenYMotionIsBlocked = true;
        this.yd *= 0.2D;
        if (xa == 0.0D && za == 0.0D) {
            this.xd *= 0.1D;
            this.zd *= 0.1D;
        }
        this.quadSize *= 1.25F;
        this.lifetime = (int) (8.0D / (this.random.nextFloat() * 0.8D + 0.2D));
        this.hasPhysics = false;
        this.pickSprite(sprites);
    }

    @Override
    public @NotNull ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(@NotNull SimpleParticleType options, @NotNull ClientLevel level,
                                       double x, double y, double z, double xa, double ya, double za) {
            return new SanguinareParticle(level, x, y, z, xa, ya, za, this.sprites);
        }
    }
}
