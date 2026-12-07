package dev.xkmc.youkaishomecoming.fabric.client.mixin;

import dev.xkmc.youkaishomecoming.fabric.client.DrunkView;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
abstract class DrunkInputMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void youkaishomecoming$drunkInput(boolean slow, float scale, CallbackInfo callback) {
        DrunkView.adjustInput((KeyboardInput) (Object) this);
    }
}
