package dev.xkmc.youkaishomecoming.fabric.mixin;

import dev.xkmc.youkaishomecoming.fabric.ReimuResponse;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class FleshWitnessMixin {
    @Inject(method = "eat(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/food/FoodProperties;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("HEAD"))
    private void youkaishomecoming$checkFleshWitnesses(Level level, ItemStack stack, FoodProperties food,
                                                      CallbackInfoReturnable<ItemStack> callback) {
        if (!level.isClientSide) {
            ReimuResponse.ate((LivingEntity) (Object) this, stack);
        }
    }
}
