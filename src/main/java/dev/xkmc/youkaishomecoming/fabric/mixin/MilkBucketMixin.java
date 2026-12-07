package dev.xkmc.youkaishomecoming.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.xkmc.youkaishomecoming.fabric.DanmakuGraze;
import dev.xkmc.youkaishomecoming.fabric.FleshFoods;
import dev.xkmc.youkaishomecoming.fabric.HigiEffect;
import dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.MilkBucketItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(MilkBucketItem.class)
abstract class MilkBucketMixin {
    @WrapOperation(method = "finishUsingItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;removeAllEffects()Z"))
    private boolean youkaishomecoming$keepUncurableEffects(LivingEntity entity, Operation<Boolean> original) {
        var earthy = BuiltInRegistries.MOB_EFFECT.getHolder(YoukaisHomecoming.id("earthy")).orElseThrow();
        boolean removed = false;
        for (var effect : List.copyOf(entity.getActiveEffects())) {
            if (effect.is(FleshFoods.YOUKAIFYING) || effect.is(DanmakuGraze.YOUKAIFIED) || effect.is(earthy)
                    || effect.is(DanmakuGraze.FAIRY) || effect.is(HigiEffect.EFFECT)) continue;
            removed |= entity.removeEffect(effect.getEffect());
        }
        return removed;
    }
}

