package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

record IronPotRecipe(List<InputItem> input, ItemStack result, int time) implements Recipe<IronPotRecipe.Input> {
    record InputItem(Optional<Ingredient> ingredient, Optional<ResourceLocation> fluid) {
        static final Codec<InputItem> CODEC = Codec.either(Ingredient.CODEC_NONEMPTY,
                RecordCodecBuilder.<InputItem>create(instance -> instance.group(
                        ResourceLocation.CODEC.fieldOf("type").forGetter(input -> YoukaisHomecoming.id("slip_bottle")),
                        ResourceLocation.CODEC.fieldOf("fluid").forGetter(input -> input.fluid.orElseThrow())
                ).apply(instance, (type, fluid) -> new InputItem(Optional.empty(), Optional.of(fluid))))
                ).xmap(value -> value.map(ingredient -> new InputItem(Optional.of(ingredient), Optional.empty()), input -> input),
                        input -> input.ingredient.isPresent() ? com.mojang.datafixers.util.Either.left(input.ingredient.get())
                                : com.mojang.datafixers.util.Either.right(input));
        static final StreamCodec<RegistryFriendlyByteBuf, InputItem> STREAM = StreamCodec.composite(
                ByteBufCodecs.optional(Ingredient.CONTENTS_STREAM_CODEC), InputItem::ingredient,
                ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), InputItem::fluid, InputItem::new);

        boolean test(ItemStack stack) {
            return ingredient.map(value -> value.test(stack)).orElseGet(() -> fluid
                    .map(BuiltInRegistries.FLUID::get).filter(value -> CondimentFlasks.containsServing(stack, value)).isPresent());
        }

        ItemStack[] hintItems() {
            if (ingredient.isPresent()) return ingredient.get().getItems();
            var contained = fluid.map(BuiltInRegistries.FLUID::get).orElse(null);
            return contained instanceof KitchenFluid kitchen ? CondimentFlasks.hintItems(kitchen) : new ItemStack[0];
        }
    }

    static final RecipeSerializer<IronPotRecipe> SERIALIZER = new KitchenRecipeSerializer<>(
            RecordCodecBuilder.mapCodec(instance -> instance.group(
                    InputItem.CODEC.listOf(1, 12).fieldOf("input").forGetter(IronPotRecipe::input),
                    ItemStack.STRICT_CODEC.fieldOf("result").forGetter(IronPotRecipe::result),
                    Codec.intRange(1, Integer.MAX_VALUE).fieldOf("time").forGetter(IronPotRecipe::time)
            ).apply(instance, IronPotRecipe::new)),
            StreamCodec.composite(InputItem.STREAM.apply(ByteBufCodecs.list(12)), IronPotRecipe::input,
                    ItemStack.STREAM_CODEC, IronPotRecipe::result, ByteBufCodecs.VAR_INT, IronPotRecipe::time, IronPotRecipe::new));

    @Override public boolean matches(Input contents, Level level) {
        return remainingInputs(contents) != null;
    }

    @org.jetbrains.annotations.Nullable
    List<InputItem> remainingInputs(Input contents) {
        if (result.getItem().getCraftingRemainingItem() != contents.container
                || contents.complete && contents.size() != input.size()) return null;
        var remaining = new ArrayList<>(input);
        for (var stack : contents.items) {
            int index = 0;
            while (index < remaining.size() && !remaining.get(index).test(stack)) index++;
            if (index == remaining.size()) return null;
            remaining.remove(index);
        }
        return remaining;
    }

    record Input(Item container, List<ItemStack> items, boolean complete) implements RecipeInput {
        @Override public int size() { return items.size(); }
        @Override public ItemStack getItem(int slot) { return items.get(slot); }
    }

    @Override public ItemStack assemble(Input contents, HolderLookup.Provider access) { return result.copy(); }
    @Override public ItemStack getResultItem(HolderLookup.Provider access) { return result; }
    @Override public RecipeSerializer<?> getSerializer() { return SERIALIZER; }
    @Override public RecipeType<?> getType() { return IronCookware.RECIPE; }
    @Override public boolean canCraftInDimensions(int width, int height) { return false; }
    @Override public boolean isSpecial() { return true; }
}
