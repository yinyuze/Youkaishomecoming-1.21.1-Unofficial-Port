package dev.xkmc.youkaishomecoming.fabric.mixin;

import dev.xkmc.youkaishomecoming.fabric.UnconsciousEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class LivingEntityUnconsciousMixin {
    @Inject(method = "canBeSeenAsEnemy", at = @At("HEAD"), cancellable = true)
    private void youkaishomecoming$hideUnconsciousPlayer(CallbackInfoReturnable<Boolean> callback) {
        if ((Object) this instanceof Player player
                && player.hasEffect(UnconsciousEffect.EFFECT)) callback.setReturnValue(false);
    }
}
