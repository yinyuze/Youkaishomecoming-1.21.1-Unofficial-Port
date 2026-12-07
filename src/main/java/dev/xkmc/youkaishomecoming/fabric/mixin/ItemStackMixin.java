package dev.xkmc.youkaishomecoming.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.Codec;
import dev.xkmc.youkaishomecoming.fabric.LegacySaveData;
import dev.xkmc.youkaishomecoming.fabric.ReimuHairbandItem;
import dev.xkmc.youkaishomecoming.fabric.RumiaHairbandItem;
import dev.xkmc.youkaishomecoming.fabric.CirnoHairbandItem;
import dev.xkmc.youkaishomecoming.fabric.KoishiHatItem;
import dev.xkmc.youkaishomecoming.fabric.FrogHats;
import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ItemStack.class)
abstract class ItemStackMixin {
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/core/DefaultedRegistry;holderByNameCodec()Lcom/mojang/serialization/Codec;"))
    private static Codec<Holder<Item>> youkaishomecoming$readLegacyDanmakuIds(Codec<Holder<Item>> current) {
        return LegacySaveData.readDanmakuIds(current);
    }

    @ModifyVariable(method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Consumer;)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int youkaishomecoming$limitHairbandWear(int damage) {
        var item = ((ItemStack) (Object) this).getItem();
        return item instanceof ReimuHairbandItem || item instanceof RumiaHairbandItem
                || item instanceof CirnoHairbandItem || item instanceof KoishiHatItem
                || item instanceof FrogHats.Hat ? Math.min(damage, 1) : damage;
    }
}

