package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class MarisaSpellItem extends CharacterSpellItem {
    MarisaSpellItem(Properties properties) {
        super(properties, () -> LaserItem.get(false, DyeColor.WHITE), false);
    }

    @Override
    protected Cast createCast(ServerLevel level, LivingEntity owner, @Nullable LivingEntity target, ItemStack stack) {
        return new MasterSpark(level, owner);
    }

    private static final class MasterSpark implements Cast {
        private final ServerLevel level;
        private final LivingEntity owner;
        private int age;

        private MasterSpark(ServerLevel level, LivingEntity owner) {
            this.level = level;
            this.owner = owner;
        }

        @Override
        public boolean tick() {
            if (!available(level, owner)) return true;

            Vec3 origin = center(owner);
            Vec3 forward = owner.getViewVector(1);
            if (age == 0) {
                DanmakuLaser.shoot(level, owner, origin, forward, DanmakuLaser.Kind.MARISA, DyeColor.YELLOW);
            } else if (age > 20) {
                RandomSource random = owner.getRandom();
                DanmakuOrientation orientation = DanmakuOrientation.of(forward);
                for (int i = 0; i < 10; i++) {
                    Vec3 velocity = spread(orientation, random, 15).scale(random.nextDouble() + 2);
                    DanmakuBullet.shoot(level, owner, origin.add(forward.scale(i * 1.4 + 2)), velocity,
                            Vec3.ZERO, 40, DanmakuShape.STAR.damage, DanmakuShape.STAR, DyeColor.WHITE, true, true);
                }

                for (int i = 0; i < 5; i++) {
                    Vec3 direction = spread(orientation, random, 45);
                    double speed = random.nextDouble() * 0.3 + 0.6;
                    DanmakuBullet.shoot(level, owner, origin.add(direction.scale(speed + 1)), direction.scale(speed),
                            Vec3.ZERO, 40, DanmakuShape.SPARK.damage, DanmakuShape.SPARK, DyeColor.YELLOW, true, true);
                }
            }
            return ++age > 60;
        }

        private static Vec3 spread(DanmakuOrientation orientation, RandomSource random, double spread) {
            return orientation.rotate((random.nextDouble() * 2 - 1) * spread, (random.nextDouble() * 2 - 1) * spread);
        }
    }
}
