package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

record BasinRecipe(Ingredient input, KettleRecipe.Output output) implements Recipe<SingleRecipeInput> {
    static final RecipeSerializer<BasinRecipe> SERIALIZER = new KitchenRecipeSerializer<>(
            RecordCodecBuilder.mapCodec(instance -> instance.group(
                    Ingredient.CODEC_NONEMPTY.fieldOf("input").forGetter(BasinRecipe::input),
                    KettleRecipe.Output.CODEC.fieldOf("output").forGetter(BasinRecipe::output)
            ).apply(instance, BasinRecipe::new)),
            StreamCodec.composite(Ingredient.CONTENTS_STREAM_CODEC, BasinRecipe::input,
                    KettleRecipe.Output.STREAM, BasinRecipe::output, BasinRecipe::new));

    @Override public boolean matches(SingleRecipeInput stack, Level level) { return input.test(stack.item()); }
    @Override public ItemStack assemble(SingleRecipeInput stack, HolderLookup.Provider registries) { return ItemStack.EMPTY; }
    @Override public ItemStack getResultItem(HolderLookup.Provider registries) { return ItemStack.EMPTY; }
    @Override public boolean canCraftInDimensions(int width, int height) { return false; }
    @Override public boolean isSpecial() { return true; }
    @Override public RecipeSerializer<?> getSerializer() { return SERIALIZER; }
    @Override public RecipeType<?> getType() { return WoodBasin.RECIPE; }
}
