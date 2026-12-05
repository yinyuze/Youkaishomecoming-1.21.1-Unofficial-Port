package dev.xkmc.youkaishomecoming.mixin;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.task.TaskDanmakuAttack;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.xkmc.youkaishomecoming.compat.touhoulittlemaid.MaidDanmakuTargets;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityMaid.class)
public abstract class MaidNativeDanmakuTargetMixin {

    @ModifyReturnValue(method = "canAttack", at = @At("RETURN"), require = 1)
    private boolean youkaishomecoming$filterNativeDanmakuTargets(boolean canAttack, LivingEntity target) {
        var maid = (EntityMaid) (Object) this;
        if (!maid.level().isClientSide() && maid.getTask() instanceof TaskDanmakuAttack) {
            return MaidDanmakuTargets.canAttack(maid, target);
        }
        return canAttack;
    }
}
