package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

final class ReimuSpellItem extends CharacterSpellItem {
    private static final int PHASE_TICKS = 20;
    private static final int COUNT = 20;
    private static final float DAMAGE = 8.0F;

    ReimuSpellItem(Properties properties) {
        super(properties, YoukaisHomecoming::redCircle, true);
    }

    @Override
    protected Cast createCast(ServerLevel level, LivingEntity owner, @Nullable LivingEntity target, ItemStack stack) {
        return new Pattern(level, owner, Objects.requireNonNull(target), center(owner));
    }

    // Three stages of the original Innate Dream pattern: expand, converge, then chase the target.
    private static final class Pattern implements Cast {
        private final ServerLevel level;
        private final LivingEntity owner;
        private final LivingEntity target;
        private final Vec3 origin;
        private int age;
        private Vec3 convergenceTarget;

        private Pattern(ServerLevel level, LivingEntity owner, LivingEntity target, Vec3 origin) {
            this.level = level;
            this.owner = owner;
            this.target = target;
            this.origin = origin;
        }

        @Override
        public boolean tick() {
            if (!available(level, owner) || !available(level, target)) return true;
            if (age == PHASE_TICKS) convergenceTarget = center(target);
            if (age % PHASE_TICKS == 0) firePhase();
            return age++ == 2 * PHASE_TICKS;
        }

        private void firePhase() {
            for (int i = 0; i < COUNT; i++) {
                double angle = 2 * Math.PI * i / COUNT;
                // The opening ring is fixed to the world's horizontal plane.
                Vec3 radial = new Vec3(Math.cos(angle), 0, Math.sin(angle));
                if (age == 0) {
                    shootDecelerating(origin, radial, 8, DyeColor.LIGHT_GRAY);
                    continue;
                }

                Vec3 ringPoint = origin.add(radial.scale(8));
                Vec3 inward = convergenceTarget.subtract(ringPoint).normalize();
                if (age == PHASE_TICKS) {
                    shootDecelerating(ringPoint, inward, 6, DyeColor.PURPLE);
                    continue;
                }

                Vec3 start = ringPoint.add(inward.scale(6));
                Vec3 velocity = center(target).subtract(start).normalize();
                DanmakuBullet.shoot(level, owner, start, velocity, Vec3.ZERO,
                        40 + owner.getRandom().nextInt(20), DAMAGE, DanmakuShape.CIRCLE, DyeColor.RED, true, true);
            }
        }

        private void shootDecelerating(Vec3 start, Vec3 direction, double distance, DyeColor color) {
            Vec3 velocity = direction.scale(2 * distance / PHASE_TICKS);
            DanmakuBullet.shoot(level, owner, start, velocity, velocity.scale(-1.0 / PHASE_TICKS),
                    PHASE_TICKS, DAMAGE, DanmakuShape.CIRCLE, color, true, true);
        }
    }
}
