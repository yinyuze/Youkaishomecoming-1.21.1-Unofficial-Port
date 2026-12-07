package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

import java.util.List;

public record KettleRecipe(List<Ingredient> input, int time, Output result) implements Recipe<CraftingInput> {
    private static final MapCodec<KettleRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.listOf(1, 4).fieldOf("input").forGetter(KettleRecipe::input),
            Codec.intRange(1, Integer.MAX_VALUE).fieldOf("time").forGetter(KettleRecipe::time),
            Output.CODEC.fieldOf("result").forGetter(KettleRecipe::result)
    ).apply(instance, KettleRecipe::new));

    private static final StreamCodec<RegistryFriendlyByteBuf, KettleRecipe> STREAM = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list(4)), KettleRecipe::input,
            ByteBufCodecs.VAR_INT, KettleRecipe::time,
            Output.STREAM, KettleRecipe::result,
            KettleRecipe::new
    );

    static final RecipeSerializer<KettleRecipe> SERIALIZER = new RecipeSerializer<>() {
        @Override
        public MapCodec<KettleRecipe> codec() { return CODEC; }
        @Override
        public StreamCodec<RegistryFriendlyByteBuf, KettleRecipe> streamCodec() { return STREAM; }
    };

    @Override
    public boolean matches(CraftingInput stacks, Level level) {
        return stacks.ingredientCount() == input.size() && stacks.stackedContents().canCraft(this, null);
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        var ingredients = NonNullList.<Ingredient>create();
        ingredients.addAll(input);
        return ingredients;
    }

    @Override
    public boolean isSpecial() { return true; }
    @Override
    public boolean canCraftInDimensions(int width, int height) { return false; }
    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider access) { return ItemStack.EMPTY; }
    @Override
    public ItemStack getResultItem(HolderLookup.Provider access) { return ItemStack.EMPTY; }
    @Override
    public RecipeSerializer<?> getSerializer() { return SERIALIZER; }
    @Override
    public RecipeType<?> getType() { return Kettle.RECIPE; }

    public record Output(Fluid fluid, int amount) {
        static final Codec<Output> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BuiltInRegistries.FLUID.byNameCodec().fieldOf("id").forGetter(Output::fluid),
                Codec.intRange(1, 1000).fieldOf("amount").forGetter(Output::amount)
        ).apply(instance, Output::new));

        static final StreamCodec<RegistryFriendlyByteBuf, Output> STREAM = StreamCodec.composite(
                ByteBufCodecs.registry(net.minecraft.core.registries.Registries.FLUID), Output::fluid,
                ByteBufCodecs.VAR_INT, Output::amount,
                Output::new
        );

        long droplets() { return amount * (FluidConstants.BUCKET / 1000); }
    }
}
