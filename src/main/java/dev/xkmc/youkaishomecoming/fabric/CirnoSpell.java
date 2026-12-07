package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Queue;

final class CirnoSpell {
    private static final int EXPANSION_TICKS = 20;
    private static final double RADIUS = 12;
    private final CirnoEntity cirno;
    private final Queue<Wave> waves = new ArrayDeque<>();
    private int age;

    CirnoSpell(CirnoEntity cirno) { this.cirno = cirno; }

    void tick(ServerLevel level, LivingEntity target) {
        Vec3 center = CharacterSpellItem.center(target);
        if (age % 10 == 0) {
            var origin = CharacterSpellItem.center(cirno);
            var direction = center.subtract(origin).normalize();
            if (direction.horizontalDistance() > 0.1) direction = direction.multiply(1, 0, 1).normalize();
            var orientation = DanmakuOrientation.of(direction);
            var wave = new Wave(age + EXPANSION_TICKS, origin,
                    new DanmakuOrientation(direction.reverse(), orientation.up(), direction.reverse().cross(orientation.up())));
            waves.add(wave);
            for (int spoke = 0; spoke < 3; spoke++) {
                var radial = wave.orientation().rotate(120.0 * spoke, 0);
                var velocity = radial.scale(2 * RADIUS / EXPANSION_TICKS);
                shoot(level, origin, velocity, velocity.scale(-1.0 / EXPANSION_TICKS), EXPANSION_TICKS, DanmakuShape.MENTOS);
            }
        }
        if (!waves.isEmpty() && waves.peek().end() == age) {
            var wave = waves.remove();
            for (int spoke = 0; spoke < 3; spoke++) {
                var origin = wave.origin().add(wave.orientation().rotate(120.0 * spoke, 0).scale(RADIUS));
                var orientation = DanmakuOrientation.of(center.subtract(origin).normalize());
                for (int shot = 0; shot < 4; shot++)
                    shoot(level, origin, orientation.rotate((shot - 1.5) * 20, 0), Vec3.ZERO,
                            40 + cirno.getRandom().nextInt(20), DanmakuShape.BALL);
            }
        }
        age++;
    }

    private void shoot(ServerLevel level, Vec3 origin, Vec3 velocity, Vec3 acceleration, int lifetime, DanmakuShape shape) {
        DanmakuBullet.shoot(level, cirno, origin, velocity, acceleration, lifetime,
                (float) cirno.getAttributeValue(Attributes.ATTACK_DAMAGE), shape, DyeColor.LIGHT_BLUE, true, false);
    }

    private record Wave(int end, Vec3 origin, DanmakuOrientation orientation) {}
}
