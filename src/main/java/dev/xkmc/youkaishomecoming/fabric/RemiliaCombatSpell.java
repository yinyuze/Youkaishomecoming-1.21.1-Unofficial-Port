package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

final class RemiliaCombatSpell extends YoukaiBossSpell {
    private final List<Sweep> sweeps = new ArrayList<>();
    private int laserUntil;

    RemiliaCombatSpell(YoukaiBossEntity owner) { super(owner); }

    @Override void tick(ServerLevel level, LivingEntity target) {
        var offset = center(target).subtract(center());
        double distance = offset.length();
        var forward = offset.normalize();
        if (++age % 20 == 0) {
            int phase = age / 20 % 5;
            if (phase < 3) {
                double speed = Math.max(1, distance / 20);
                var normal = crossSection(forward).rotate((owner.getRandom().nextDouble() * 2 - 1) * 60, 0);
                var plane = new DanmakuOrientation(forward, normal, forward.cross(normal).normalize());
                sweeps.add(new Sweep(age, plane, speed, 5 + Math.min(10, target.getDeltaMovement().length() * 5),
                        (int) (15 * speed), Math.max(60, distance * 2)));
            } else if (phase == 3 && target.getDeltaMovement().length() > 1) {
                laserUntil = age + 20;
            } else if (phase == 4 && distance >= 40) {
                spear(level, center(target), forward);
            }
        }
        sweeps.removeIf(sweep -> {
            spray(level, sweep);
            return age - sweep.start() >= 20;
        });
        if (age < laserUntil) lasers(level);
    }

    private void spray(ServerLevel level, Sweep sweep) {
        var random = owner.getRandom();
        var origin = center();
        double rotation = 180 + 18 * (age - sweep.start());
        for (int shot = 0; shot < sweep.count(); shot++) {
            double yaw = rotation + 15 * (random.nextDouble() * 2 - 1);
            double pitch = sweep.verticalSpread() * random.nextGaussian();
            double speed = sweep.speed() * (0.8 + 0.4 * random.nextDouble());
            int life = (int) Math.ceil(sweep.range() / speed * (1 + random.nextDouble() * 0.1));
            var direction = sweep.plane().rotate(yaw, pitch);
            shot(level, origin, direction.scale(speed), life, DanmakuShape.BUBBLE, DyeColor.RED);
            double middle = 0.6 + 0.3 * random.nextDouble();
            shot(level, origin, direction.scale(speed * middle), (int) (life / middle * 0.8), DanmakuShape.MENTOS, DyeColor.RED);
            double low = 0.3 + 0.3 * random.nextDouble();
            shot(level, origin, direction.scale(speed * low), (int) (life / low * 0.6), DanmakuShape.BALL, DyeColor.RED);
        }
    }

    private void lasers(ServerLevel level) {
        var random = owner.getRandom();
        var origin = center();
        for (int group = 0; group < 4; group++) {
            var direction = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
            int length = 25 + random.nextInt(15);
            beam(level, origin, direction, DyeColor.LIGHT_BLUE, length, 10, 10, 140, 10, false);
            var end = origin.add(direction.scale(length));
            var plane = crossSection(direction);
            double angle = random.nextDouble() * 360;
            for (int ray = 0; ray < 3; ray++) {
                beam(level, end, plane.rotate(angle + ray * 120, 45), DyeColor.LIGHT_BLUE, 80, 20, 10, 140, 10, false);
            }
        }
    }

    private void spear(ServerLevel level, Vec3 target, Vec3 forward) {
        var start = center();
        var wanted = start.lerp(target, 0.5);
        var hit = level.clip(new ClipContext(start, wanted, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        var destination = hit.getType() == HitResult.Type.MISS ? wanted : start.lerp(hit.getLocation(), 0.9);
        teleport(level, destination);
        var origin = center();
        double distance = origin.distanceTo(target);
        int count = (int) Math.max(100, distance * 5);
        var plane = crossSection(forward);
        var random = owner.getRandom();
        for (int shot = 0; shot < count; shot++) {
            double progress = (double) shot / count;
            double radius = random.nextDouble() * progress * (1 - progress) * 4 * Math.max(1, distance / 20);
            var position = origin.lerp(target, progress * 1.2).add(plane.rotate(random.nextDouble() * 360, 0).scale(radius));
            shot(level, position, forward.scale(3), 30, DanmakuShape.MENTOS, DyeColor.RED);
        }
    }

    @Override void reset() {
        super.reset();
        sweeps.clear();
        laserUntil = 0;
    }

    private record Sweep(int start, DanmakuOrientation plane, double speed, double verticalSpread, int count, double range) {}
}
