package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class KoishiSpellItem extends CharacterSpellItem {
    private static final int BEAMS = 8;
    private static final int SWEEP_TICKS = 40;

    KoishiSpellItem(Properties properties) {
        super(properties, () -> LaserItem.get(false, DyeColor.BLUE), false);
    }

    @Override
    protected Cast createCast(ServerLevel level, LivingEntity owner, @Nullable LivingEntity target, ItemStack stack) {
        return new Sweep(level, owner);
    }

    private static final class Sweep implements Cast {
        private final ServerLevel level;
        private final LivingEntity owner;
        private int age;

        private Sweep(ServerLevel level, LivingEntity owner) {
            this.level = level;
            this.owner = owner;
        }

        @Override
        public boolean tick() {
            if (!available(level, owner)) return true;
            Vec3 origin = center(owner);
            Vec3 look = owner.getViewVector(1);
            for (int beam = 0; beam < BEAMS; beam++) {
                double angle = Math.TAU / BEAMS * (beam + (double) age / SWEEP_TICKS);
                Vec3 direction = new Vec3(-Math.sin(angle) * look.horizontalDistance(),
                        look.y, Math.cos(angle) * look.horizontalDistance());
                DanmakuLaser.shoot(level, owner, origin, direction, DanmakuLaser.Kind.KOISHI,
                        beam % 2 == 0 ? DyeColor.RED : DyeColor.BLUE);
            }
            return ++age > SWEEP_TICKS;
        }
    }
}
