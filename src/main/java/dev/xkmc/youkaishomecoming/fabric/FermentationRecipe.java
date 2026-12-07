package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Optional;

record FermentationRecipe(List<Ingredient> ingredients, List<ItemStack> results, Optional<KettleRecipe.Output> outputFluid,
                          Optional<KettleRecipe.Output> inputFluid,
                          Optional<ResourceLocation> inputFluidTag, int time) implements Recipe<FermentationRecipe.Input> {
    private static final StreamCodec<RegistryFriendlyByteBuf, FermentationRecipe> STREAM = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list(8)), FermentationRecipe::ingredients,
            ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list(8)), FermentationRecipe::results,
            ByteBufCodecs.optional(KettleRecipe.Output.STREAM), FermentationRecipe::outputFluid,
            ByteBufCodecs.optional(KettleRecipe.Output.STREAM), FermentationRecipe::inputFluid,
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), FermentationRecipe::inputFluidTag,
            ByteBufCodecs.VAR_INT, FermentationRecipe::time, FermentationRecipe::new
    );

    static final RecipeSerializer<FermentationRecipe> SERIALIZER = new KitchenRecipeSerializer<>(
            RecordCodecBuilder.mapCodec(builder -> builder.group(
                    Ingredient.CODEC_NONEMPTY.listOf(0, 8).fieldOf("ingredients").forGetter(FermentationRecipe::ingredients),
                    ItemStack.STRICT_CODEC.listOf(0, 8).fieldOf("results").forGetter(FermentationRecipe::results),
                    KettleRecipe.Output.CODEC.optionalFieldOf("outputFluid").forGetter(FermentationRecipe::outputFluid),
                    KettleRecipe.Output.CODEC.optionalFieldOf("inputFluid").forGetter(FermentationRecipe::inputFluid),
                    ResourceLocation.CODEC.optionalFieldOf("inputFluidTag").forGetter(FermentationRecipe::inputFluidTag),
                    Codec.intRange(1, Integer.MAX_VALUE).fieldOf("time").forGetter(FermentationRecipe::time)
            ).apply(builder, FermentationRecipe::new)), STREAM);

    record Input(CraftingInput items, FluidVariant fluid, long amount) implements RecipeInput {
        @Override public ItemStack getItem(int slot) { return items.getItem(slot); }
        @Override public int size() { return items.size(); }
        @Override public boolean isEmpty() { return items.isEmpty() && fluid.isBlank(); }
    }

    @Override
    public boolean matches(Input input, Level level) {
        if (input.items.ingredientCount() != ingredients.size()) return false;
        if (inputFluid.isPresent()) {
            var required = inputFluid.get();
            if (input.amount < required.droplets() || !input.fluid.isOf(required.fluid())) return false;
        } else if (inputFluidTag.isPresent()) {
            TagKey<Fluid> tag = TagKey.create(Registries.FLUID, inputFluidTag.get());
            if (input.amount != outputFluid.map(KettleRecipe.Output::droplets).orElse(FluidConstants.BUCKET)
                    || !input.fluid.getFluid().is(tag)) return false;
        } else if (!input.fluid.isBlank()) {
            return false;
        }
        return input.items.stackedContents().canCraft(this, null);
    }

    @Override public net.minecraft.core.NonNullList<Ingredient> getIngredients() {
        var list = net.minecraft.core.NonNullList.<Ingredient>create();
        list.addAll(ingredients);
        return list;
    }

    @Override public boolean isSpecial() { return true; }
    @Override public boolean canCraftInDimensions(int width, int height) { return false; }
    @Override public ItemStack assemble(Input input, HolderLookup.Provider access) { return ItemStack.EMPTY; }
    @Override public ItemStack getResultItem(HolderLookup.Provider access) { return ItemStack.EMPTY; }
    @Override public RecipeSerializer<?> getSerializer() { return SERIALIZER; }
    @Override public RecipeType<?> getType() { return FermentationTank.RECIPE; }
}
