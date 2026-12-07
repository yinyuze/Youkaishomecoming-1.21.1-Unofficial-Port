package dev.xkmc.youkaishomecoming.fabric.mixin;

import dev.xkmc.youkaishomecoming.fabric.CreateCropHarvest;
import dev.xkmc.youkaishomecoming.fabric.CreateHarvesterAccess;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.simibubi.create.content.contraptions.actors.harvester.HarvesterMovementBehaviour", remap = false)
public abstract class CreateHarvesterMixin {
    @Inject(method = "visitNewPosition", at = @At("HEAD"), cancellable = true, require = 0)
    private void youkaishomecoming$harvest(@Coerce Object context, BlockPos pos, CallbackInfo info) {
        var level = CreateHarvesterAccess.level(context);
        if (!level.isClientSide && CreateCropHarvest.tryHarvest(level, pos, stack -> CreateHarvesterAccess.collect(this, context, stack))) {
            info.cancel();
        }
    }
}



