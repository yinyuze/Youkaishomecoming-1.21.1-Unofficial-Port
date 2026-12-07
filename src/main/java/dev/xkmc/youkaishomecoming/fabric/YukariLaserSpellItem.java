package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class YukariLaserSpellItem extends CharacterSpellItem {
    YukariLaserSpellItem(Properties properties) {
        super(properties, () -> LaserItem.get(false, DyeColor.RED), false);
    }

    @Override
    protected Cast createCast(ServerLevel level, LivingEntity owner, @Nullable LivingEntity target, ItemStack stack) {
        return new Mesh(level, owner, target);
    }

    static Cast castFromMob(ServerLevel level, LivingEntity owner, LivingEntity target) {
        return new Mesh(level, owner, target);
    }

    private static final class Mesh implements Cast {
        private final ServerLevel level;
        private final LivingEntity owner;
        private final @Nullable LivingEntity target;
        private final Vec3 origin;
        private final Vec3 left;
        private final Vec3 right;
        private final Vec3 castDirection;
        private Vec3 lastTarget;
        private int age;

        private Mesh(ServerLevel level, LivingEntity owner, @Nullable LivingEntity target) {
            this.level = level;
            this.owner = owner;
            this.target = target;
            origin = center(owner);
            castDirection = owner.getViewVector(1);
            if (target != null) lastTarget = center(target);
            Vec3 forward = lastTarget == null ? castDirection : lastTarget.subtract(origin).normalize();
            var orientation = DanmakuOrientation.of(forward.multiply(1, 0.5, 1).normalize());
            left = orientation.rotate(-45, 0);
            right = orientation.rotate(45, 0);
        }

        @Override
        public boolean tick() {
            if (!available(level, owner)) return true;
            if (target != null && available(level, target)) lastTarget = center(target);
            beam(left, DyeColor.RED);
            beam(right, DyeColor.BLUE);
            if (age == 20) barrage(DyeColor.RED);
            if (age == 40) barrage(DyeColor.BLUE);
            return ++age > 120;
        }

        private void beam(Vec3 axis, DyeColor color) {
            Vec3 anchor = origin.add(axis.scale(1 + age * 0.5));
            Vec3 direction = DanmakuOrientation.of(axis).rotate(90, owner.getRandom().nextDouble() * 360);
            DanmakuLaser.shoot(level, owner, anchor, direction, DanmakuLaser.Kind.YUKARI, color);
        }

        private void barrage(DyeColor color) {
            Vec3 direction = lastTarget == null ? castDirection : lastTarget.subtract(center(owner)).normalize();
            var orientation = DanmakuOrientation.of(direction);
            salvo(orientation, color, DanmakuShape.BUBBLE, 5);
            salvo(orientation, color, DanmakuShape.MENTOS, 50);
        }

        private void salvo(DanmakuOrientation orientation, DyeColor color, DanmakuShape shape, int count) {
            RandomSource random = owner.getRandom();
            Vec3 pos = center(owner);
            for (int i = 0; i < count; i++) {
                double fraction = (double) i / count;
                Vec3 velocity = orientation.rotate((random.nextDouble() * 2 - 1) * 30 * fraction,
                        (random.nextDouble() * 2 - 1) * 30 * fraction).scale(1 - 0.5 * fraction);
                DanmakuBullet.shoot(level, owner, pos, velocity, Vec3.ZERO, 60 + random.nextInt(20),
                        shape.damage, shape, color, true, true);
            }
        }
    }
}
