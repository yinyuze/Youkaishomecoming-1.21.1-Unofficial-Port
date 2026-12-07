package dev.xkmc.youkaishomecoming.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.xkmc.youkaishomecoming.fabric.FrogHats;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.animal.frog.ShootTongue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ShootTongue.class)
abstract class FrogHatTongueMixin {
    @WrapOperation(method = "checkExtraStartConditions(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/animal/frog/Frog;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/frog/Frog;canEat(Lnet/minecraft/world/entity/LivingEntity;)Z"))
    private boolean youkaishomecoming$canEatRaider(LivingEntity target, Operation<Boolean> original, ServerLevel level, Frog frog) {
        return FrogHats.canEat(frog, target) || original.call(target);
    }

    @WrapOperation(method = "eatEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;remove(Lnet/minecraft/world/entity/Entity$RemovalReason;)V"))
    private void youkaishomecoming$ateRaider(Entity target, Entity.RemovalReason reason, Operation<Void> original, ServerLevel level, Frog frog) {
        FrogHats.onEat(frog, target);
        original.call(target, reason);
    }
}
