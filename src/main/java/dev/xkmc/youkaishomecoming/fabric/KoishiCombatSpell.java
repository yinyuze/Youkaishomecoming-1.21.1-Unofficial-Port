package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Queue;

final class KoishiCombatSpell extends YoukaiBossSpell {
    private final Queue<FollowUp> homing = new ArrayDeque<>();

    KoishiCombatSpell(YoukaiBossEntity owner) { super(owner); }

    @Override void tick(ServerLevel level, LivingEntity target) {
        var origin = center();
        var position = center(target);
        var offset = position.subtract(origin);
        double distance = offset.length();
        ++age;
        if (age % 2 == 0) {
            for (int beam = 0; beam < 10; beam++) {
                double t = 0.024 * age + beam * 17;
                var start = new Vec3(origin.x + 32 * Math.cos(1.47 * t) * Math.cos(t),
                        Math.min(origin.y - 15, position.y - 10), origin.z + 32 * Math.cos(1.47 * t) * Math.sin(t));
                var direction = new Vec3(Math.cos(4 * t), 3, Math.cos(4 * t)).normalize();
                beam(level, start, direction, DyeColor.BLUE, 60, 10, 4, 20, 4, false);
            }
        }
        if (age % 4 == 0) {
            double rotation = age * Math.PI / 20;
            var direction = new Vec3(Math.cos(rotation), 0, Math.sin(rotation));
            var speed = direction.scale(0.4);
            shot(level, origin, speed, speed.scale(-0.05), 20, DanmakuShape.MENTOS, DyeColor.RED);
            homing.add(new FollowUp(age + 20, origin.add(direction.scale(4))));
        }
        if (!homing.isEmpty() && homing.peek().tick() == age) {
            var start = homing.remove().origin();
            shot(level, start, position.subtract(start).normalize(), 40 + owner.getRandom().nextInt(20), DanmakuShape.MENTOS, DyeColor.RED);
        }
        if (age % 10 == 0) {
            var orientation = DanmakuOrientation.of(offset.normalize());
            double angle = owner.getRandom().nextDouble() * 360;
            for (int shot = 0; shot < 24; shot++)
                shot(level, origin, orientation.rotate(angle + shot * 15, 0).scale(Math.max(0.6, distance / 40)),
                        40, DanmakuShape.BALL, DyeColor.RED);
        }
        if (distance <= 26 || distance < 32 && owner.getRandom().nextDouble() > 0.2 + 1 / (32 - distance)) return;
        var future = position.add(target.getDeltaMovement().scale(4));
        var direction = future.subtract(origin).normalize();
        var orientation = crossSection(direction);
        double min = Math.max(0, 32 - distance);
        double max = Math.max(min, future.distanceTo(origin) - distance);
        for (int ray = 0; ray < 4; ray++) {
            double length = distance + min + owner.getRandom().nextDouble() * (max - min);
            shot(level, origin.add(direction.scale(length + 0.3)), orientation.rotate(owner.getRandom().nextDouble() * 360, -30).scale(0.1),
                    40, DanmakuShape.CIRCLE, DyeColor.PINK);
        }
        if (distance > 32) {
            var relative = target.position().subtract(origin).normalize();
            var destination = origin.add(relative.scale(32));
            if (level.hasChunkAt(net.minecraft.core.BlockPos.containing(destination))
                    && level.noCollision(target, target.getBoundingBox().move(destination.subtract(target.position())))) {
                target.teleportTo(destination.x, destination.y, destination.z);
                target.setDeltaMovement(relative.reverse());
                target.hurtMarked = true;
                target.hasImpulse = true;
            }
        }
    }

    @Override void reset() {
        super.reset();
        homing.clear();
    }

    private record FollowUp(int tick, Vec3 origin) {}
}
