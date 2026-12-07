package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class ClownpieceSpellItem extends CharacterSpellItem {
    ClownpieceSpellItem(Properties properties) {
        super(properties, () -> DanmakuItem.get(DanmakuShape.STAR, DyeColor.RED), false);
    }

    @Override
    protected Cast createCast(ServerLevel level, LivingEntity owner, @Nullable LivingEntity target, ItemStack stack) {
        return new Pattern(level, owner, target, DanmakuOrientation.of(owner.getViewVector(1)));
    }

    private static final class Pattern implements Cast {
        private final ServerLevel level;
        private final LivingEntity owner;
        private final @Nullable LivingEntity target;
        private final DanmakuOrientation orientation;
        private final double openingAngle;
        private final int openingSign;
        private final Vec3[] sweepDirections = new Vec3[4];
        private Vec3 targetPosition;
        private double secondAngle;
        private int age;

        Pattern(ServerLevel level, LivingEntity owner, @Nullable LivingEntity target, DanmakuOrientation orientation) {
            this.level = level;
            this.owner = owner;
            this.target = target;
            this.orientation = orientation;
            if (target != null) targetPosition = center(target);
            openingAngle = owner.getRandom().nextDouble() * 20;
            openingSign = owner.getRandom().nextBoolean() ? 1 : -1;
        }

        @Override
        public boolean tick() {
            if (!available(level, owner)) return true;
            if (target != null && available(level, target)) targetPosition = center(target);
            if (age == 60) secondAngle = (owner.getRandom().nextDouble() * 2 - 1) * 60;
            if (age < 100 && age % 60 < 40) spray();
            for (int i = 0; i < 3; i++) {
                double angle = (openingAngle + i * 30) * openingSign;
                sweep(i, age - 10 * i + 1, angle, DyeColor.BLUE);
            }
            sweep(3, age - 60 + 1, secondAngle, DyeColor.RED);
            return ++age >= 100;
        }

        private void spray() {
            int stage = age % 10;
            double spin = (age / 10 % 2 == 0) ? 9 : -9;
            boolean first = age < 60;
            var shape = first ? DanmakuShape.STAR : DanmakuShape.SPARK;
            var color = first ? DyeColor.RED : DyeColor.BLUE;
            var random = owner.getRandom();
            Vec3 origin = center(owner);
            for (int stream = 0; stream < 3; stream++) {
                for (int row = -2; row <= 2; row++) {
                    double yaw = (stage - 5 + (stream + random.nextDouble()) / 3) * spin;
                    Vec3 velocity = orientation.rotate(yaw, random.nextInt(-3, 3) + row * 15).scale(0.8);
                    fire(origin.add(velocity.scale(stream / 3.0)), velocity, (int) (50 * (1 + random.nextDouble() * 0.5)),
                            shape, color);
                }
            }
        }

        private void sweep(int index, int time, double tilt, DyeColor color) {
            if (time < 0 || time > 21) return;
            if (time == 0 || sweepDirections[index] == null) {
                sweepDirections[index] = index == 1 || index == 2
                        ? (targetPosition == null ? orientation.forward() : targetPosition.subtract(center(owner)).normalize())
                        : orientation.forward();
            }
            if (time == 0) return;
            Vec3 forward = sweepDirections[index];
            var around = orientation;
            var vertical = new DanmakuOrientation(around.up(), forward, around.side());
            for (int sign : new int[]{-1, 1}) {
                Vec3 normal = vertical.rotate(tilt * sign, 0);
                var plane = new DanmakuOrientation(forward, normal, forward.cross(normal).normalize());
                double progress = time / 20.0;
                Vec3 velocity = plane.rotate((45 + 180 * progress) * sign, 0).scale(0.5);
                Vec3 origin = center(owner);
                int life = 5 + time * 2;
                Vec3 direction = plane.rotate((-45 + 90 * progress) * sign, (-15 + 30 * progress) * sign);
                DanmakuBullet.shoot(level, owner, origin, velocity, Vec3.ZERO, life, DanmakuShape.MENTOS.damage,
                        DanmakuShape.MENTOS, color, true, true, 0, position -> release(position, direction, color));
            }
        }

        private void release(Vec3 position, Vec3 direction, DyeColor color) {
            if (!available(level, owner)) return;
            if (color == DyeColor.RED) {
                Vec3 aim = target != null && available(level, target) ? center(target) : targetPosition;
                if (aim == null) return;
                direction = aim.subtract(position).normalize();
            }
            DanmakuLaser.shoot(level, owner, position, direction, DanmakuLaser.Kind.CLOWNPIECE, color);
            fire(position, Vec3.ZERO, 80, DanmakuShape.MENTOS, color);
        }

        private boolean fire(Vec3 origin, Vec3 velocity, int life, DanmakuShape shape, DyeColor color) {
            return DanmakuBullet.shoot(level, owner, origin, velocity, Vec3.ZERO, life, shape.damage,
                    shape, color, true, true);
        }
    }
}
