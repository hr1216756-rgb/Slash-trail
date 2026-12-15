package com.slashtrail;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SimpleAnimatedParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/** Partikel jejak: diam di tempat, menyusut seperti lebar pita Bedrock, dan memudar di paruh kedua umurnya. */
public class TrailParticle extends SimpleAnimatedParticle {
    private final float baseSize;

    TrailParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites, float scale) {
        super(level, x, y, z, sprites, 0.0F);
        this.xd = 0.0;
        this.yd = 0.0;
        this.zd = 0.0;
        this.hasPhysics = false;
        this.lifetime = Config.lifetime;
        this.baseSize = Config.size * scale;
        this.quadSize = this.baseSize;
        this.setColor(Config.color);
        this.setSpriteFromAge(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        // Bedrock menyusutkan lebar pita 1 -> .5625 -> .25 -> .0625 -> 0 dalam 0,2 dtk, yaitu (1 - t)^2.
        float k = 1.0F - Math.min(1.0F, (float) this.age / (float) this.lifetime);
        this.quadSize = this.baseSize * k * k;
        // SimpleAnimatedParticle memudarkan alpha sendiri; ditimpa agar jejak selalu tipis dan tidak menumpuk jadi putih pekat.
        this.setAlpha(Config.alpha * k);
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType options, ClientLevel level,
                                       double x, double y, double z,
                                       double xAux, double yAux, double zAux,
                                       RandomSource random) {
            return new TrailParticle(level, x, y, z, this.sprites, (float) xAux);
        }
    }
}
