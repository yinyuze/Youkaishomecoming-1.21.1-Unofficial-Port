package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class MystiaSpellItem extends CharacterSpellItem {
    MystiaSpellItem(Properties properties) {
        super(properties, () -> DanmakuItem.get(DanmakuShape.MENTOS, DyeColor.GREEN), false);
    }

    @Override
    protected Cast createCast(ServerLevel level, LivingEntity owner, @Nullable LivingEntity target, ItemStack stack) {
        DanmakuOrientation orientation = DanmakuOrientation.of(aim(owner, target));
        int sign = owner.getRandom().nextBoolean() ? 1 : -1;
        return new Fan(level, owner, orientation, sign);
    }

    static Cast castFromMob(ServerLevel level, LivingEntity owner, LivingEntity target, int sign) {
        return new Fan(level, owner, DanmakuOrientation.of(center(target).subtract(center(owner)).normalize()), sign);
    }

    private static final class Fan implements Cast {
        private final ServerLevel level;
        private final LivingEntity owner;
        private final DanmakuOrientation orientation;
        private final int sign;
        private int age;

        private Fan(ServerLevel level, LivingEntity owner, DanmakuOrientation orientation, int sign) {
            this.level = level;
            this.owner = owner;
            this.orientation = orientation;
            this.sign = sign;
        }

        @Override
        public boolean tick() {
            if (!available(level, owner)) return true;
            if (age % 2 == 0) {
                Vec3 origin = center(owner);
                double yaw = sign * (age / 2.0 - 7.25) * 10;
                for (int row = 0; row < 3; row++) {
                    Vec3 direction = orientation.rotate(yaw, (row - 1.25) * 10);
                    for (int shot = 0; shot < 10; shot++) {
                        var trajectory = new SpellTrajectory.Mystia(origin, direction, shot + 1, 15 - shot / 2);
                        DanmakuBullet.shoot(level, owner, trajectory, 80, DanmakuShape.MENTOS, DyeColor.LIME);
                    }
                }
            }
            return ++age >= 30;
        }
    }
}
