package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

record SoupBaseRecipe(ResourceLocation id, int color, int time, List<IronPotRecipe.InputItem> input) implements Recipe<IronPotRecipe.Input> {
    static final RecipeSerializer<SoupBaseRecipe> SERIALIZER = new KitchenRecipeSerializer<>(
            RecordCodecBuilder.mapCodec(instance -> instance.group(
                    ResourceLocation.CODEC.fieldOf("id").forGetter(SoupBaseRecipe::id),
                    Codec.INT.fieldOf("color").forGetter(SoupBaseRecipe::color),
                    Codec.intRange(0, Integer.MAX_VALUE).fieldOf("time").forGetter(SoupBaseRecipe::time),
                    IronPotRecipe.InputItem.CODEC.listOf(1, 12).fieldOf("input").forGetter(SoupBaseRecipe::input)
            ).apply(instance, SoupBaseRecipe::new)),
            StreamCodec.composite(ResourceLocation.STREAM_CODEC, SoupBaseRecipe::id, ByteBufCodecs.INT, SoupBaseRecipe::color,
                    ByteBufCodecs.VAR_INT, SoupBaseRecipe::time,
                    IronPotRecipe.InputItem.STREAM.apply(ByteBufCodecs.list(12)), SoupBaseRecipe::input, SoupBaseRecipe::new));

    @Override public boolean matches(IronPotRecipe.Input contents, Level level) {
        var remaining = new ArrayList<>(contents.items());
        for (var ingredient : input) {
            int index = 0;
            while (index < remaining.size() && !ingredient.test(remaining.get(index))) index++;
            if (index == remaining.size()) return false;
            remaining.remove(index);
        }
        return true;
    }
    @Override public ItemStack assemble(IronPotRecipe.Input contents, HolderLookup.Provider registries) { return ItemStack.EMPTY; }
    @Override public ItemStack getResultItem(HolderLookup.Provider registries) { return ItemStack.EMPTY; }
    @Override public RecipeSerializer<?> getSerializer() { return SERIALIZER; }
    @Override public RecipeType<?> getType() { return IronCookware.SOUP; }
    @Override public boolean canCraftInDimensions(int width, int height) { return false; }
    @Override public boolean isSpecial() { return true; }
}
