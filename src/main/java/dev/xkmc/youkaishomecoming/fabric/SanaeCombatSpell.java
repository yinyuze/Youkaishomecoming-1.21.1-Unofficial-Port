package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

final class SanaeCombatSpell extends YoukaiBossSpell {
    private static final DyeColor[] COLORS = {DyeColor.LIGHT_BLUE, DyeColor.CYAN, DyeColor.LIME, DyeColor.YELLOW, DyeColor.LIGHT_GRAY};
    private final List<RotatingStar> stars = new ArrayList<>();
    private final List<GrainWave> grains = new ArrayList<>();
    private int flyingTicks;
    private boolean far;

    SanaeCombatSpell(YoukaiBossEntity owner) { super(owner); }

    @Override void tick(ServerLevel level, LivingEntity target) {
        var origin = center();
        var position = center(target);
        var direction = position.subtract(origin).normalize();
        flyingTicks = target.onGround() ? 0 : flyingTicks + 1;
        if (++age % 20 == 0) far = flyingTicks >= 40 || origin.distanceToSqr(position) >= 25 * 25;
        if (far && age % 20 == 0) {
            double speed = Math.max(1, origin.distanceTo(position) / 30) + target.getDeltaMovement().length() * 1.5;
            grains.add(new GrainWave(age, origin, position, crossSection(direction), speed));
        } else if (!far) {
            if (age % 10 == 0) shot(level, origin, direction.scale(0.6), 80, DanmakuShape.CIRCLE, DyeColor.RED);
            if (age % 40 == 0) {
                var horizontal = direction.multiply(1, 0, 1).normalize();
                if (horizontal.lengthSqr() > 0.01) {
                    var plane = DanmakuOrientation.of(horizontal);
                    var start = new Vec3(origin.x, position.y, origin.z);
                    for (int side : new int[]{-1, 1})
                        stars.add(new RotatingStar(age, start.add(plane.rotate(side * 45, 0).scale(8)), plane, (side + 1) * 90));
                }
            }
        }
        stars.removeIf(star -> {
            int tick = age - star.start();
            if (tick % 2 == 0)
                beam(level, star.origin(), star.plane().rotate(9 * tick + star.offset(), 0),
                        DyeColor.LIGHT_BLUE, 40, 10, 4, 12, 4, false);
            return tick >= 40;
        });
        grains.removeIf(wave -> tickGrains(level, wave));
    }

    private boolean tickGrains(ServerLevel level, GrainWave wave) {
        int tick = age - wave.start();
        if (tick % 2 != 0 || !(tick < 10 || tick >= 25 && tick < 35)) return tick >= 50;
        for (int ring = 0; ring < 5; ring++) {
            var origin = wave.origin().add(wave.plane().rotate(ring * 72, 0).scale(12));
            var forward = wave.target().subtract(origin).normalize();
            var plane = crossSection(forward);
            for (int grain = 0; grain < 5; grain++) {
                var velocity = plane.rotate(grain * 72 + ring * 18, 72).scale(wave.speed());
                if (tick < 10) shot(level, origin, velocity, 25, DanmakuShape.CIRCLE, DyeColor.RED);
                else {
                    var end = origin.add(velocity.scale(25));
                    var random = owner.getRandom();
                    for (int burst = 0; burst < 3; burst++) {
                        var scatter = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize().scale(0.7);
                        shot(level, end, scatter, 60 + random.nextInt(40), DanmakuShape.BALL, COLORS[grain]);
                    }
                }
            }
            if (tick < 10) shot(level, origin, forward.scale(wave.speed()), 60, DanmakuShape.CIRCLE, DyeColor.RED);
        }
        return false;
    }

    @Override void reset() {
        super.reset();
        stars.clear();
        grains.clear();
        flyingTicks = 0;
        far = false;
    }

    private record RotatingStar(int start, Vec3 origin, DanmakuOrientation plane, double offset) {}
    private record GrainWave(int start, Vec3 origin, Vec3 target, DanmakuOrientation plane, double speed) {}
}
