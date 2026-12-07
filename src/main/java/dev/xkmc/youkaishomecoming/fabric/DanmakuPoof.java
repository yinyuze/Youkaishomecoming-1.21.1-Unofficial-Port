package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ScalableParticleOptionsBase;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class DanmakuPoof extends ScalableParticleOptionsBase {
    private static final MapCodec<DanmakuPoof> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.VECTOR3F.fieldOf("color").forGetter(DanmakuPoof::color),
            SCALE.fieldOf("scale").forGetter(DanmakuPoof::getScale)
    ).apply(instance, DanmakuPoof::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, DanmakuPoof> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VECTOR3F, DanmakuPoof::color, ByteBufCodecs.FLOAT, DanmakuPoof::getScale, DanmakuPoof::new);

    public static final ParticleType<DanmakuPoof> TYPE = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
            YoukaisHomecoming.id("danmaku_poof"), new ParticleType<DanmakuPoof>(false) {
                @Override
                public MapCodec<DanmakuPoof> codec() {
                    return CODEC;
                }

                @Override
                public StreamCodec<? super RegistryFriendlyByteBuf, DanmakuPoof> streamCodec() {
                    return STREAM_CODEC;
                }
            });

    private final Vector3f color;

    private DanmakuPoof(Vector3f color, float scale) {
        super(scale);
        this.color = color;
    }

    public Vector3f color() {
        return color;
    }

    @Override
    public ParticleType<DanmakuPoof> getType() {
        return TYPE;
    }

    static void erase(Entity projectile) {
        if (projectile.isRemoved() || projectile.level().isClientSide) return;
        projectile.level().broadcastEntityEvent(projectile, EntityEvent.POOF);
        projectile.discard();
    }

    static void ball(DanmakuBullet bullet) {
        Vec3 origin = bullet.position().add(0, bullet.getBbHeight() * 0.5, 0);
        double radius = bullet.getBbWidth() * 0.5;
        var level = bullet.level();
        var random = level.random;
        var particle = of(bullet.color());
        int count = (int) (100 * radius * radius);
        for (int i = 0; i < count; i++) {
            Vec3 direction = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
            Vec3 position = origin.add(direction.scale(radius));
            Vec3 velocity = direction.scale(0.3 * radius);
            level.addAlwaysVisibleParticle(particle, position.x, position.y, position.z, velocity.x, velocity.y, velocity.z);
        }
    }

    static void line(DanmakuLaser laser) {
        Level level = laser.level();
        Vec3 start = laser.position();
        Vec3 segment = laser.poofEndpoint().subtract(start);
        int count = (int) (5 * segment.length());
        var particle = of(laser.color());
        for (int i = 0; i < count; i++) {
            Vec3 position = start.add(segment.scale((double) i / count));
            level.addParticle(particle, position.x, position.y, position.z, 0, 0, 0);
        }
    }

    private static DanmakuPoof of(DyeColor color) {
        return new DanmakuPoof(Vec3.fromRGB24(color.getTextColor()).toVector3f(), 1);
    }
}
