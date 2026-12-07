package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

public final class CoffeeEffects {
    private static final net.minecraft.resources.ResourceLocation SOBER = YoukaisHomecoming.id("sober");
    private static final net.minecraft.resources.ResourceLocation YOUKAIFYING = YoukaisHomecoming.id("youkaifying");
    private static final net.minecraft.resources.ResourceLocation YOUKAIFIED = YoukaisHomecoming.id("youkaified");

    private CoffeeEffects() {
    }

    public static boolean isSober(LivingEntity entity) {
        return BuiltInRegistries.MOB_EFFECT.getHolder(SOBER).filter(entity::hasEffect).isPresent();
    }

    public static boolean blocksTransformation(LivingEntity entity, MobEffectInstance effect) {
        return (effect.getEffect().is(YOUKAIFYING) || effect.getEffect().is(YOUKAIFIED)) && isSober(entity);
    }

    public static void clearEffectsWhileSober(LivingEntity entity) {
        if (entity.level().isClientSide || !isSober(entity)) return;
        entity.removeEffect(MobEffects.CONFUSION);
        BuiltInRegistries.MOB_EFFECT.getHolder(YOUKAIFYING).ifPresent(entity::removeEffect);
        BuiltInRegistries.MOB_EFFECT.getHolder(YOUKAIFIED).ifPresent(entity::removeEffect);
    }
}
