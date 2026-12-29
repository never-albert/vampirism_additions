package com.never_albert.vampirismadditions.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.FlyTowardsPositionParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import org.jetbrains.annotations.NotNull;

/**
 * Purple enchanting table glyphs flying from bookshelves to a lectern while a heritage is researched
 * (1:1 backport of Vampirism 2.0 HeritageGlyphParticleProvider).
 */
public class HeritageGlyphParticleProvider implements ParticleProvider<SimpleParticleType> {
    private final FlyTowardsPositionParticle.EnchantProvider delegate;

    public HeritageGlyphParticleProvider(SpriteSet sprites) {
        this.delegate = new FlyTowardsPositionParticle.EnchantProvider(sprites);
    }

    @Override
    public Particle createParticle(@NotNull SimpleParticleType type, @NotNull ClientLevel level,
                                   double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
        Particle particle = this.delegate.createParticle(type, level, x, y, z, xSpeed, ySpeed, zSpeed);
        if (particle != null) {
            float brightness = level.random.nextFloat() * 0.6F + 0.4F;
            particle.setColor(0.9F * brightness, 0.3F * brightness, brightness);
        }
        return particle;
    }
}
