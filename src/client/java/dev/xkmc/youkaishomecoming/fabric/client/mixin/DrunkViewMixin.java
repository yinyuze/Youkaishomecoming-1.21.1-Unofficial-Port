package dev.xkmc.youkaishomecoming.fabric.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.xkmc.youkaishomecoming.fabric.client.DrunkView;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class DrunkViewMixin {
    @Inject(method = "bobHurt", at = @At("HEAD"))
    private void youkaishomecoming$drunkView(PoseStack pose, float ticks, CallbackInfo callback) {
        DrunkView.adjustCamera(pose, ticks);
    }
}
