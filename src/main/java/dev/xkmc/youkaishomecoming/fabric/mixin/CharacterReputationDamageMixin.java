package dev.xkmc.youkaishomecoming.fabric.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.xkmc.youkaishomecoming.fabric.CharacterReputation;
import dev.xkmc.youkaishomecoming.fabric.MaidTargetRules;
import dev.xkmc.youkaishomecoming.fabric.FrogHats;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
abstract class CharacterReputationDamageMixin {
    @WrapOperation(method = "hurt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;actuallyHurt(Lnet/minecraft/world/damagesource/DamageSource;F)V"))
    private void youkaishomecoming$recordCharacterDamage(LivingEntity entity, DamageSource source, float damage,
                                                         Operation<Void> original) {
        damage = FrogHats.modifyMagicDamage(source, damage);
        if (!(entity instanceof Mob character) || !CharacterReputation.isCharacter(character) || entity.level().isClientSide) {
            float before = entity.getHealth();
            original.call(entity, source, damage);
            if (!entity.level().isClientSide) MaidTargetRules.recordAttack(entity, source, before - entity.getHealth());
            return;
        }
        var attacker = source.getEntity();
        boolean first = character.getTarget() != attacker && character.getLastHurtByMob() != attacker;
        float before = character.getHealth();
        original.call(entity, source, damage);
        MaidTargetRules.recordAttack(entity, source, before - entity.getHealth());
        CharacterReputation.onHurt(character, source, before - character.getHealth(), first);
    }
}
