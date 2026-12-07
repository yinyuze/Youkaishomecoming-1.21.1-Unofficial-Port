package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

final class MarisaCombatSpell extends YoukaiBossSpell {
    private enum Pattern { MASTER_SPARK, EARTH_LIGHT, BLACK_HOLE }
    private static final DyeColor[] COLORS = {DyeColor.RED, DyeColor.YELLOW, DyeColor.GREEN, DyeColor.CYAN, DyeColor.BLUE};
    private Pattern pattern;
    private Vec3 sparkDirection = Vec3.ZERO;

    MarisaCombatSpell(YoukaiBossEntity owner) { super(owner); }

    @Override void tick(ServerLevel level, LivingEntity target) {
        var origin = center();
        var position = center(target);
        var offset = position.subtract(origin);
        if (pattern == null) {
            double distance = offset.length();
            boolean fast = target.getDeltaMovement().horizontalDistance() > 0.7;
            boolean r0 = owner.getRandom().nextDouble() < 0.3;
            boolean r1 = owner.getRandom().nextDouble() < 0.3;
            if (!r0 && (distance < 8 || r1 || distance > 32 && !fast)) pattern = Pattern.MASTER_SPARK;
            else pattern = r0 || distance > 32 && fast ? Pattern.EARTH_LIGHT : Pattern.BLACK_HOLE;
            sparkDirection = offset.normalize();
        }
        switch (pattern) {
            case MASTER_SPARK -> spark(level, origin, offset.normalize());
            case EARTH_LIGHT -> earthLight(level, position);
            case BLACK_HOLE -> blackHole(level, origin, position);
        }
        if (++age > 100) reset();
    }

    private void spark(ServerLevel level, Vec3 origin, Vec3 direction) {
        if (age == 0) beam(level, origin, sparkDirection, DyeColor.YELLOW, 80, 20, 1, 1, 1, true);
        if (age <= 20) return;
        double distance = sparkDirection.distanceTo(direction);
        sparkDirection = sparkDirection.lerp(direction, distance < 0.1 ? 1 : 0.1 / distance);
        var plane = DanmakuOrientation.of(sparkDirection);
        var random = owner.getRandom();
        for (int star = 0; star < 20; star++) {
            var velocity = plane.rotate(random.nextDouble() * 30 - 15, random.nextDouble() * 30 - 15).scale(2 + random.nextDouble());
            shot(level, origin.add(sparkDirection.scale(star * 1.4 + 2)), velocity, 40, DanmakuShape.STAR, DyeColor.WHITE);
        }
        for (int spark = 0; spark < 10; spark++) {
            var velocity = plane.rotate(random.nextDouble() * 120 - 60, random.nextDouble() * 120 - 60).scale(0.6 + 0.3 * random.nextDouble());
            shot(level, origin, velocity, 40, DanmakuShape.SPARK, DyeColor.YELLOW);
        }
    }

    private void earthLight(ServerLevel level, Vec3 target) {
        var random = owner.getRandom();
        for (int laser = 0; laser < 2; laser++) {
            var position = target.add(random.nextGaussian() * 10, 0, random.nextGaussian() * 10);
            var air = BlockPos.containing(position);
            if (!level.hasChunkAt(air)) continue;
            int ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, air).getY();
            if (ground < air.getY() - 20) position = position.add(0, -20, 0);
            else if (ground < air.getY()) position = new Vec3(position.x, ground - 1, position.z);
            var direction = new Vec3(random.nextGaussian(), 5, random.nextGaussian()).normalize();
            beam(level, position, direction, random.nextBoolean() ? DyeColor.RED : DyeColor.BLUE, 80, 20, 20, 60, 20, false);
        }
    }

    private void blackHole(ServerLevel level, Vec3 position, Vec3 target) {
        var origin = new Vec3(position.x, Math.max(position.y, target.y) + 24, position.z);
        var plane = DanmakuOrientation.of(new Vec3(1, 0, 0));
        for (int arm = 0; arm < 5; arm++) {
            for (int ring = 0; ring < 3; ring++) {
                var start = origin.add(plane.rotate(age * 7 + 72 * arm + 24 * ring, 0).scale(age * 0.2));
                double speed = (0.35 + ring * 0.2 + Math.sin(age * 0.1 + arm) * 0.15) * 0.8;
                for (int shot = 0; shot < 5; shot++) {
                    var velocity = plane.rotate(-4 * age + 72 * shot + 24 * ring, 0).scale(speed);
                    shot(level, start, velocity, new Vec3(0, -0.05, 0), 40, DanmakuShape.SPARK, COLORS[arm]);
                }
            }
        }
    }

    @Override void reset() {
        super.reset();
        pattern = null;
    }
}
