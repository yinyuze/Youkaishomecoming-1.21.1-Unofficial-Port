package dev.xkmc.youkaishomecoming.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.xkmc.youkaishomecoming.fabric.CoffeeEffects;
import dev.xkmc.youkaishomecoming.fabric.TeaGarden;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.PhantomSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.sugar.Local;

@Mixin(PhantomSpawner.class)
abstract class PhantomSpawnerCoffeeMixin {
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;isSpectator()Z"))
    private boolean youkaishomecoming$skipSober(boolean spectator, @Local ServerPlayer player) {
        return spectator || CoffeeEffects.isSober(player)
                || TeaGarden.wearsCamellia(player);
    }
}
