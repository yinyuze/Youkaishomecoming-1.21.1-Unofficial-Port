package dev.xkmc.youkaishomecoming.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.xkmc.danmakuapi.api.IDanmakuEntity;
import dev.xkmc.danmakuapi.content.entity.DanmakuBulletEntity;
import dev.xkmc.danmakuapi.content.entity.DanmakuLaserEntity;
import dev.xkmc.youkaishomecoming.compat.touhoulittlemaid.MaidDanmakuTargets;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({DanmakuBulletEntity.class, DanmakuLaserEntity.class})
public abstract class MaidDanmakuCollisionMixin {

    @ModifyReturnValue(method = "canHitEntity", at = @At("RETURN"), require = 1)
    private boolean youkaishomecoming$filterMaidDanmaku(boolean canHit, Entity target) {
        if (!canHit || target.level().isClientSide()) return canHit;
        var projectile = ((IDanmakuEntity) this).self();
        return MaidDanmakuTargets.canHit(projectile.getOwner(), target);
    }
}
