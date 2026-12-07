package dev.xkmc.youkaishomecoming.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.xkmc.youkaishomecoming.fabric.FrogHats;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.FrogAttackablesSensor;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.animal.frog.Frog;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(FrogAttackablesSensor.class)
abstract class FrogHatSensorMixin {
    @ModifyReturnValue(method = "isMatchingEntity", at = @At("RETURN"))
    private boolean youkaishomecoming$targetsRaiders(boolean original, LivingEntity attacker, LivingEntity target) {
        if (original) return true;
        if (!(attacker instanceof Frog frog) || !FrogHats.canEat(frog, target)) return false;
        var brain = frog.getBrain();
        // Lithium folds the vanilla prey tag into its attackability check. Keep the
        // hat's prey extension separate, with the same restrictions as the vanilla sensor.
        return !brain.hasMemoryValue(MemoryModuleType.HAS_HUNTING_COOLDOWN)
                && target.closerThan(frog, FrogAttackablesSensor.TARGET_DETECTION_DISTANCE)
                && !brain.getMemory(MemoryModuleType.UNREACHABLE_TONGUE_TARGETS).orElse(List.of()).contains(target.getUUID())
                && Sensor.isEntityAttackable(frog, target);
    }
}
