package dev.xkmc.youkaishomecoming.fabric.client;

import dev.xkmc.youkaishomecoming.fabric.DanmakuPoof;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.DustParticleBase;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.LightTexture;

final class DanmakuPoofParticle extends DustParticleBase<DanmakuPoof> {
    private DanmakuPoofParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz,
                                DanmakuPoof options, SpriteSet sprites) {
        super(level, x, y, z, vx, vy, vz, options, sprites);
        float brightness = random.nextFloat() * 0.4F + 0.6F;
        rCol = randomizeColor(options.color().x(), brightness);
        gCol = randomizeColor(options.color().y(), brightness);
        bCol = randomizeColor(options.color().z(), brightness);
    }

    @Override
    public int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    static ParticleProvider<DanmakuPoof> provider(SpriteSet sprites) {
        return (options, level, x, y, z, vx, vy, vz) -> new DanmakuPoofParticle(level, x, y, z, vx, vy, vz, options, sprites);
    }
}
