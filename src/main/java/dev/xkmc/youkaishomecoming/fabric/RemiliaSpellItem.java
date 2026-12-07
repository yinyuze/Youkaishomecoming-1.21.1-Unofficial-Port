package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class RemiliaSpellItem extends CharacterSpellItem {
    private static final int SWEEP_TICKS = 20;

    RemiliaSpellItem(Properties properties) {
        super(properties, () -> DanmakuItem.get(DanmakuShape.BUBBLE, DyeColor.RED), false);
    }

    @Override
    protected Cast createCast(ServerLevel level, LivingEntity owner, @Nullable LivingEntity target, ItemStack stack) {
        return new Sweep(level, owner, DanmakuOrientation.of(owner.getViewVector(1)));
    }

    private static final class Sweep implements Cast {
        private final ServerLevel level;
        private final LivingEntity owner;
        private final DanmakuOrientation orientation;
        private int age;

        private Sweep(ServerLevel level, LivingEntity owner, DanmakuOrientation orientation) {
            this.level = level;
            this.owner = owner;
            this.orientation = orientation;
        }

        @Override
        public boolean tick() {
            if (!available(level, owner)) return true;
            RandomSource random = owner.getRandom();
            Vec3 origin = center(owner);
            double angle = -90 + 360.0 / SWEEP_TICKS * age;
            for (int i = 0; i < 15; i++) {
                Vec3 direction = orientation.rotate(angle + 15 * (random.nextDouble() * 2 - 1), 8 * random.nextGaussian());
                double speed = 1.6 + 0.8 * random.nextDouble();
                int lifetime = (int) Math.ceil(80 / speed * (1 + random.nextDouble() * 0.1));
                fire(origin, direction.scale(speed), lifetime, DanmakuShape.BUBBLE);
                double mid = 0.6 + 0.3 * random.nextDouble();
                fire(origin, direction.scale(speed * mid), (int) (lifetime / mid * 0.8), DanmakuShape.MENTOS);
                double low = 0.3 + 0.3 * random.nextDouble();
                fire(origin, direction.scale(speed * low), (int) (lifetime / low * 0.6), DanmakuShape.BALL);
            }
            return ++age > SWEEP_TICKS;
        }

        private void fire(Vec3 origin, Vec3 velocity, int lifetime, DanmakuShape shape) {
            DanmakuBullet.shoot(level, owner, origin, velocity, Vec3.ZERO, lifetime, shape.damage,
                    shape, DyeColor.RED, true, true);
        }
    }
}
