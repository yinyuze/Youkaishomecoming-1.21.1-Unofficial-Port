package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class SanaeSpellItem extends CharacterSpellItem {
    private static final DyeColor[] COLORS = {DyeColor.LIME, DyeColor.RED, DyeColor.BLUE};
    private static final int DRAW_TICKS = 20;
    private static final int WAVE_SPACING = 10;

    SanaeSpellItem(Properties properties) {
        super(properties, () -> DanmakuItem.get(DanmakuShape.SPARK, DyeColor.GREEN), false);
    }

    @Override
    protected Cast createCast(ServerLevel level, LivingEntity owner, @Nullable LivingEntity target, ItemStack stack) {
        return new Pattern(level, owner, aim(owner, target));
    }

    private static final class Pattern implements Cast {
        private final ServerLevel level;
        private final LivingEntity owner;
        private final DanmakuOrientation orientation;
        private final double initialAngle;
        private int age;

        private Pattern(ServerLevel level, LivingEntity owner, Vec3 forward) {
            this.level = level;
            this.owner = owner;
            this.orientation = DanmakuOrientation.of(forward);
            this.initialAngle = owner.getRandom().nextDouble() * 360;
        }

        @Override
        public boolean tick() {
            if (!available(level, owner)) return true;

            for (int wave = 0; wave < COLORS.length; wave++) {
                int stageTick = age - wave * WAVE_SPACING;
                if (stageTick < 0 || stageTick >= DRAW_TICKS) continue;
                drawStar(wave, stageTick);
            }
            return ++age >= DRAW_TICKS + (COLORS.length - 1) * WAVE_SPACING;
        }

        private void drawStar(int wave, int stageTick) {
            Vec3 origin = center(owner).add(0, -0.3, 0);
            double rotation = initialAngle + wave * 120;
            for (int edge = 0; edge < 5; edge++) {
                Vec3 start = orientation.rotate(rotation + edge * 144, 0);
                Vec3 end = orientation.rotate(rotation + (edge + 1) * 144, 0);
                for (int sample = 0; sample < 2; sample++) {
                    Vec3 radial = start.lerp(end, (stageTick + sample * 0.5) / DRAW_TICKS);
                    var trajectory = new SpellTrajectory.Sanae(origin.add(radial.scale(4)), radial, DRAW_TICKS - stageTick + 5);
                    DanmakuBullet.shoot(level, owner, trajectory, 65 + DRAW_TICKS - stageTick, DanmakuShape.SPARK, COLORS[wave]);
                }
            }
        }

    }
}
