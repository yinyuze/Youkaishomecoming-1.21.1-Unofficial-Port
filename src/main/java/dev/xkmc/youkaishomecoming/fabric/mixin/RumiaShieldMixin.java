package dev.xkmc.youkaishomecoming.fabric.mixin;

import dev.xkmc.youkaishomecoming.fabric.RumiaEntity;
import dev.xkmc.youkaishomecoming.fabric.KoishiAmbush;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class RumiaShieldMixin {
    @Inject(method = "hurt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;hurtCurrentlyUsedShield(F)V"))
    private void youkaishomecoming$blockRumiaCharge(DamageSource source, float damage, CallbackInfoReturnable<Boolean> callback) {
        if (source.getDirectEntity() instanceof RumiaEntity rumia) rumia.onShieldBlock();
        KoishiAmbush.onShieldBlock((LivingEntity) (Object) this, source);
    }
}
