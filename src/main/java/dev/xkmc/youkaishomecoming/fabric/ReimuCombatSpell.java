package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

final class ReimuCombatSpell {
    private final ReimuEntity reimu;
    private final List<Ring> rings = new ArrayList<>();
    private final List<Intercept> intercepts = new ArrayList<>();
    private int tick;
    private boolean border;
    private boolean abyss;

    ReimuCombatSpell(ReimuEntity reimu) { this.reimu = reimu; }

    void tick(ServerLevel level, LivingEntity target) {
        var center = CharacterSpellItem.center(target);
        var origin = CharacterSpellItem.center(reimu);
        var forward = center.subtract(origin).normalize();
        double distance = origin.distanceTo(center);
        if (++tick % 10 == 0) {
            if (tick / 10 % 5 < 3) {
                var orientation = DanmakuOrientation.of(forward);
                var radial = orientation.rotate(90, (reimu.getRandom().nextDouble() * 2 - 1) * 30);
                var plane = plane(radial, forward.cross(radial));
                rings.add(distance > 40 ? new Ring(origin, plane, 32, 32, 10, 20, 3, 0, DanmakuShape.CIRCLE)
                        : new Ring(origin, plane, 8, 6, 20, 20, 1, 0, DanmakuShape.CIRCLE));
            } else if (distance > 40) intercept(level, target, center);
        }
        if (border) border(level, origin, forward, distance);
        rings.removeIf(ring -> ring.tick(level, center));
        intercepts.removeIf(intercept -> intercept.tick(level, center));
    }

    void hurt(LivingEntity target) {
        border = true;
        abyss |= reimu.getHealth() < reimu.getMaxHealth() * 0.5;
        var origin = CharacterSpellItem.center(reimu);
        var center = CharacterSpellItem.center(target);
        var random = reimu.getRandom();
        var direction = random.nextBoolean() ? new Vec3(1, 0, 0) : center.subtract(origin).normalize();
        var radial = DanmakuOrientation.of(direction).rotate(90, 60 * random.nextDouble() - 30);
        var normal = direction.cross(radial);
        var orientation = plane(radial, normal);
        int sign = random.nextBoolean() ? 1 : -1;
        boolean far = center.distanceToSqr(origin) > 1600;
        for (int i = 0; i <= 5; i++) {
            var ringPlane = plane(orientation.rotate(sign * (i - 2) * 11.25, 0), normal);
            rings.add(far ? new Ring(origin, ringPlane, 32, 32, 10, 8, 3, i * 2, DanmakuShape.BUBBLE)
                    : new Ring(origin, ringPlane, 24, 18, 20, 8, 1, i * 2, DanmakuShape.BUBBLE));
        }
    }

    void clearShots() {
        tick = 0;
        rings.clear();
        intercepts.clear();
    }

    boolean hasBorder() { return border; }
    boolean isAbyss() { return abyss; }
    void loadPhase(boolean border, boolean abyss) {
        this.border = border;
        this.abyss = abyss;
    }

    private void border(ServerLevel level, Vec3 origin, Vec3 forward, double distance) {
        var orientation = DanmakuOrientation.of(forward);
        double rotation = Math.toDegrees(Math.atan2(-forward.x, forward.z));
        for (int shot = 0; shot < 8; shot++) {
            var speed = orientation.rotate(45 * shot - rotation, 0).scale(Mth.clamp(distance / 30, 1.5, 3));
            shoot(level, origin, speed, Vec3.ZERO, 40, DanmakuShape.BALL, DyeColor.YELLOW);
        }
    }

    private void intercept(ServerLevel level, LivingEntity target, Vec3 position) {
        var motion = target.getDeltaMovement();
        double speed = motion.length();
        if (speed < 0.1) return;
        var direction = motion.normalize();
        var destination = position.add(direction.scale(Math.max(24, speed * 20)));
        if (destination.y < level.getMinBuildHeight()) destination = new Vec3(destination.x, position.y, destination.z);
        if (!level.hasChunkAt(net.minecraft.core.BlockPos.containing(destination))) return;
        if (!level.noCollision(reimu, reimu.getBoundingBox().move(destination.subtract(reimu.position())))) return;
        var previous = reimu.position();
        reimu.teleportTo(destination.x, destination.y, destination.z);
        level.broadcastEntityEvent(reimu, EntityEvent.TELEPORT);
        level.gameEvent(GameEvent.TELEPORT, reimu.position(), GameEvent.Context.of(reimu));
        if (!reimu.isSilent()) {
            level.playSound(null, previous.x, previous.y, previous.z, SoundEvents.ENDERMAN_TELEPORT, reimu.getSoundSource(), 1, 1);
            reimu.playSound(SoundEvents.ENDERMAN_TELEPORT, 1, 1);
        }
        if (speed >= 0.5) intercepts.add(new Intercept(position, direction));
    }

    private static DanmakuOrientation plane(Vec3 radial, Vec3 normal) {
        return new DanmakuOrientation(radial, normal, radial.cross(normal).normalize());
    }

    private void shoot(ServerLevel level, Vec3 origin, Vec3 velocity, Vec3 acceleration, int lifetime, DanmakuShape shape, DyeColor color) {
        DanmakuBullet.shoot(level, reimu, origin, velocity, acceleration, lifetime, shape.damage, shape, color, true, true);
    }

    private final class Ring {
        private final Vec3 origin;
        private final DanmakuOrientation plane;
        private final int expansionRadius;
        private final int convergenceDistance;
        private final int phaseTicks;
        private final int count;
        private final double speed;
        private final DanmakuShape shape;
        private int age;
        private Vec3 convergenceTarget;

        private Ring(Vec3 origin, DanmakuOrientation plane, int expansionRadius, int convergenceDistance, int phaseTicks,
                     int count, double speed, int delay, DanmakuShape shape) {
            this.origin = origin;
            this.plane = plane;
            this.expansionRadius = expansionRadius;
            this.convergenceDistance = convergenceDistance;
            this.phaseTicks = phaseTicks;
            this.count = count;
            this.speed = speed;
            this.shape = shape;
            age = -delay;
        }

        boolean tick(ServerLevel level, Vec3 target) {
            if (age == phaseTicks) convergenceTarget = target;
            if (age == 0 || age == phaseTicks || age == 2 * phaseTicks) {
                for (int shot = 0; shot < count; shot++) fire(level, target, plane.rotate(360.0 * shot / count, 0));
            }
            return age++ == 2 * phaseTicks;
        }

        private void fire(ServerLevel level, Vec3 target, Vec3 radial) {
            if (age == 0) {
                slow(level, origin, radial, expansionRadius, DyeColor.LIGHT_GRAY);
                return;
            }
            var edge = origin.add(radial.scale(expansionRadius));
            var inward = convergenceTarget.subtract(edge).normalize();
            if (age == phaseTicks) {
                slow(level, edge, inward, convergenceDistance, DyeColor.PURPLE);
                return;
            }
            var start = edge.add(inward.scale(convergenceDistance));
            shoot(level, start, target.subtract(start).normalize().scale(speed), Vec3.ZERO, 40 + reimu.getRandom().nextInt(20),
                    shape, abyss ? DyeColor.BLUE : DyeColor.RED);
        }

        private void slow(ServerLevel level, Vec3 start, Vec3 direction, double distance, DyeColor color) {
            var speed = direction.scale(2 * distance / phaseTicks);
            shoot(level, start, speed, speed.scale(-1.0 / phaseTicks), phaseTicks, shape, color);
        }
    }

    private final class Intercept {
        private Vec3 position;
        private final Vec3 direction;
        private int age;

        private Intercept(Vec3 position, Vec3 direction) {
            this.position = position;
            this.direction = direction;
        }

        boolean tick(ServerLevel level, Vec3 target) {
            position = position.lerp(target, 0.05);
            var orientation = DanmakuOrientation.of(direction);
            for (int arm = 0; arm < 8; arm++) {
                var off = orientation.rotate(45 * arm, 0);
                var start = position.add(direction).add(off.scale(32));
                var normal = DanmakuOrientation.of(off);
                var plane = new DanmakuOrientation(normal.up(), normal.forward(), normal.side());
                for (int shot = 0; shot < 8; shot++) {
                    var velocity = plane.rotate(45 * shot + age * 18, 0).scale(2).subtract(off);
                    shoot(level, start, velocity, Vec3.ZERO, Math.min(80 - age, 40) + reimu.getRandom().nextInt(10),
                            DanmakuShape.BUBBLE, DyeColor.YELLOW);
                }
            }
            return ++age >= 80;
        }
    }
}
