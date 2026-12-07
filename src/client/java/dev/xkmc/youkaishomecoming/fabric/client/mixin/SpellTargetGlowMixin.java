package dev.xkmc.youkaishomecoming.fabric.client.mixin;

import dev.xkmc.youkaishomecoming.fabric.client.SpellTargetHighlight;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
abstract class SpellTargetGlowMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void youkaishomecoming$highlightSpellTarget(Entity entity, CallbackInfoReturnable<Boolean> result) {
        if (SpellTargetHighlight.contains(entity)) result.setReturnValue(true);
    }
}
