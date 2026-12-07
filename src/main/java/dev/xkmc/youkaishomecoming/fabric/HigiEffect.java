package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.Properties;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class HigiEffect extends MobEffect {
    public static final Holder<MobEffect> EFFECT = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, id("higi"), new HigiEffect());
    private static int healingPeriod = 60;

    private HigiEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xffd700);
        addAttributeModifier(Attributes.ATTACK_DAMAGE, id("higi"), 0.1F, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, id("higi_spd"), 0.1F, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    static void configure(Properties properties) {
        healingPeriod = (int) HomecomingConfig.number(properties, "higiHealingPeriod", 60, 0, 10000, true);
    }

    @Override public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) { return true; }

    @Override public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        int period = healingPeriod >> Math.min(amplifier, 30);
        if (entity.hasEffect(DanmakuGraze.FAIRY)) period /= 3;
        if (entity.getHealth() < entity.getMaxHealth() && entity.tickCount % Math.max(1, period) == 0) entity.heal(1);
        return true;
    }
}
