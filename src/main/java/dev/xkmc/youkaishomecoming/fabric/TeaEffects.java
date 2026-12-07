package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import java.util.WeakHashMap;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class TeaEffects {
    private static final net.minecraft.resources.ResourceLocation REFRESHING_ID = id("refreshing");
    private static final net.minecraft.resources.ResourceLocation THICK_ID = id("thick");
    static final Holder<MobEffect> POLYPHENOLS = register("tea_polyphenols", new Polyphenols());
    static final Holder<MobEffect> REFRESHING = register("refreshing", new TeaEffect(MobEffectCategory.BENEFICIAL, 0xd0c3a5));
    static final Holder<MobEffect> THICK = register("thick", new TeaEffect(MobEffectCategory.BENEFICIAL, 0x534b40));
    static final Holder<MobEffect> MEDITATION = register("meditation", new Meditation());
    static final Holder<MobEffect> SMOOTHING = register("smoothing", new TeaEffect(MobEffectCategory.BENEFICIAL, 0x949537));
    static final Holder<MobEffect> BREATHING = register("breathing", new TeaEffect(MobEffectCategory.BENEFICIAL, 0x949537));
    private static int healingPeriod = 60;
    private static float smoothingHealingFactor = 1.5F;

    static void configure(java.util.Properties settings) {
        healingPeriod = (int) HomecomingConfig.number(settings, "teaHealingPeriod", 60, 0, 10000, true);
        smoothingHealingFactor = (float) HomecomingConfig.number(settings, "smoothingHealingFactor", 1.5, 1, 100, false);
    }

    private static Holder<MobEffect> register(String path, MobEffect effect) {
        return Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, id(path), effect);
    }

    public static boolean ignoresFire(LivingEntity entity, DamageSource source) {
        return source.is(DamageTypeTags.IS_FIRE) && has(entity, REFRESHING_ID);
    }

    public static float reduceDamage(LivingEntity entity, DamageSource source, float amount) {
        if (!source.is(DamageTypeTags.BYPASSES_EFFECTS) && !source.is(DamageTypeTags.BYPASSES_RESISTANCE)
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            int reduction = (has(entity, THICK_ID) ? 1 : 0) + LunarGarden.fullMoonReduction(entity);
            return Math.max(0, amount - reduction);
        }
        return amount;
    }

    public static boolean blocksEffect(LivingEntity entity, MobEffectInstance effect) {
        return effect.is(MobEffects.WITHER) && has(entity, THICK_ID)
                || effect.is(MobEffects.POISON) && entity.hasEffect(SMOOTHING);
    }

    public static float scaleHealing(LivingEntity entity, float amount) {
        if (entity.hasEffect(SMOOTHING)) amount *= smoothingHealingFactor;
        if (entity.hasEffect(DanmakuGraze.FAIRY)) amount *= (float) HomecomingConfig.transformationRules().fairyHealingFactor();
        return amount;
    }

    public static void afterEffects(LivingEntity entity) {
        if (entity.level().isClientSide) return;
        if (entity.isOnFire() && has(entity, REFRESHING_ID)) entity.clearFire();
        if (entity.hasEffect(MobEffects.WITHER) && has(entity, THICK_ID)) entity.removeEffect(MobEffects.WITHER);
        if (entity.hasEffect(MobEffects.POISON) && entity.hasEffect(SMOOTHING)) entity.removeEffect(MobEffects.POISON);
    }

    private static boolean has(LivingEntity entity, net.minecraft.resources.ResourceLocation id) {
        return BuiltInRegistries.MOB_EFFECT.getHolder(id).filter(entity::hasEffect).isPresent();
    }

    private static class TeaEffect extends MobEffect {
        TeaEffect(MobEffectCategory category, int color) { super(category, color); }
    }

    private static final class Polyphenols extends TeaEffect {
        Polyphenols() {
            super(MobEffectCategory.BENEFICIAL, -5727850);
            addAttributeModifier(Attributes.ATTACK_SPEED, id("tea"), 0.05F, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        }

        @Override
        public boolean applyEffectTick(LivingEntity entity, int amplifier) {
            var level = entity.level();
            if (!level.isClientSide && level.isDay() && entity.getLightLevelDependentMagicValue() > 0.5F
                    && level.canSeeSky(net.minecraft.core.BlockPos.containing(entity.getX(), entity.getEyeY(), entity.getZ()))) {
                entity.heal(1 << amplifier);
            }
            return true;
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            return healingPeriod > 0 && duration % healingPeriod == 0;
        }
    }

    private static final class Meditation extends TeaEffect {
        private final WeakHashMap<Player, Integer> positions = new WeakHashMap<>();

        Meditation() { super(MobEffectCategory.BENEFICIAL, 0x949537); }

        @Override
        public boolean applyEffectTick(LivingEntity entity, int amplifier) {
            if (entity instanceof Player player && !entity.level().isClientSide) {
                int position = player.position().hashCode();
                Integer previous = positions.put(player, position);
                if (previous != null && previous == position) player.giveExperiencePoints(1);
            }
            return true;
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            return duration % Math.max(10, 60 / (amplifier + 1)) == 0;
        }
    }
}
