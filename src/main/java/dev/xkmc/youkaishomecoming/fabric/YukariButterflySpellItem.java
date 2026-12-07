package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

final class YukariButterflySpellItem extends CharacterSpellItem {
    YukariButterflySpellItem(Properties properties) {
        super(properties, () -> DanmakuItem.get(DanmakuShape.BUTTERFLY, DyeColor.MAGENTA), false);
    }

    @Override
    protected Cast createCast(ServerLevel level, LivingEntity owner, @Nullable LivingEntity target, ItemStack stack) {
        return () -> {
            if (available(level, owner)) {
                var orientation = DanmakuOrientation.of(aim(owner, target));
                launch(level, owner, orientation, DyeColor.CYAN, 1);
                launch(level, owner, orientation, DyeColor.MAGENTA, -1);
            }
            return true;
        };
    }

    static void launch(ServerLevel level, LivingEntity owner, DanmakuOrientation orientation, DyeColor color, int spin) {
        var random = owner.getRandom();
        var origin = center(owner);
        for (int i = 0; i < 100; i++) {
            double yaw = 360.0 * i / 100;
            double pitch = (random.nextDouble() * 2 - 1) * 45;
            var forward = orientation.rotate(yaw, pitch);
            var normal = orientation.rotate(yaw, pitch + 90);
            var side = forward.cross(normal).normalize();
            double radius = 12 + 8 * (random.nextDouble() * 2 - 1);
            var trajectory = new SpellTrajectory.Yukari(origin, forward, side, radius, spin * 0.8 / 12);
            DanmakuBullet.shoot(level, owner, trajectory, 130 + random.nextInt(40), DanmakuShape.BUTTERFLY, color);
        }
    }
}
