package dev.xkmc.youkaishomecoming.fabric.mixin;

import dev.xkmc.youkaishomecoming.fabric.CoffeeEffects;
import dev.xkmc.youkaishomecoming.fabric.TeaEffects;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class LivingEntityCoffeeMixin {
    @ModifyVariable(method = "heal", at = @At("HEAD"), argsOnly = true)
    private float youkaishomecoming$scaleTeaHealing(float amount) {
        return TeaEffects.scaleHealing((LivingEntity) (Object) this, amount);
    }

    @Inject(method = "tickEffects", at = @At("TAIL"))
    private void youkaishomecoming$clearEffectsWhileSober(CallbackInfo callback) {
        CoffeeEffects.clearEffectsWhileSober((LivingEntity) (Object) this);
        TeaEffects.afterEffects((LivingEntity) (Object) this);
    }

    @Inject(method = "canBeAffected", at = @At("HEAD"), cancellable = true)
    private void youkaishomecoming$checkSober(MobEffectInstance effect, CallbackInfoReturnable<Boolean> callback) {
        var self = (LivingEntity) (Object) this;
        if (CoffeeEffects.blocksTransformation(self, effect)
                || TeaEffects.blocksEffect(self, effect)
                || dev.xkmc.youkaishomecoming.fabric.FleshFoods.blocksTransformation(self, effect)) {
            callback.setReturnValue(false);
        }
    }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void youkaishomecoming$protectFromFire(DamageSource source, float amount, CallbackInfoReturnable<Boolean> callback) {
        if (TeaEffects.ignoresFire((LivingEntity) (Object) this, source)) {
            callback.setReturnValue(false);
        }
    }

    @Inject(method = "getDamageAfterMagicAbsorb", at = @At("RETURN"), cancellable = true)
    private void youkaishomecoming$reduceDamage(DamageSource source, float amount, CallbackInfoReturnable<Float> callback) {
        float reduced = TeaEffects.reduceDamage((LivingEntity) (Object) this, source, callback.getReturnValueF());
        if (reduced != callback.getReturnValueF()) callback.setReturnValue(reduced);
    }
}

