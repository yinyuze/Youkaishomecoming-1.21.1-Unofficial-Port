package dev.xkmc.youkaishomecoming.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FishingHook.class)
abstract class LampreyFishingMixin {
    private static final TagKey<Biome> CRAB_FISHING = TagKey.create(Registries.BIOME, YoukaisHomecoming.id("crab_fishing"));

    @ModifyExpressionValue(method = "retrieve", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"))
    private ObjectArrayList<ItemStack> youkaishomecoming$lampreyCatch(ObjectArrayList<ItemStack> original) {
        var hook = (FishingHook) (Object) this;
        var level = hook.level();
        boolean lamprey = level.random.nextFloat() < 0.1F;
        boolean crab = level.getBiome(hook.blockPosition()).is(CRAB_FISHING) && level.random.nextFloat() < 0.25F;
        if (!lamprey && !crab) return original;
        var catchItem = BuiltInRegistries.ITEM.get(YoukaisHomecoming.id(crab ? "crab" : "raw_lamprey"));
        return ObjectArrayList.of(catchItem.getDefaultInstance());
    }
}
