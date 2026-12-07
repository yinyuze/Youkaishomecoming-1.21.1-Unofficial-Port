package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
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

import java.util.List;

public record MokaRecipe(String group, List<Ingredient> ingredients, ItemStack result, ItemStack container,
                         float experience, int time) implements Recipe<CraftingInput> {
    private static final MapCodec<MokaRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.optionalFieldOf("group", "").forGetter(MokaRecipe::group),
            Ingredient.CODEC_NONEMPTY.listOf(1, MokaEntity.INPUTS).fieldOf("ingredients").forGetter(MokaRecipe::ingredients),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(MokaRecipe::result),
            ItemStack.STRICT_CODEC.optionalFieldOf("container", ItemStack.EMPTY).forGetter(MokaRecipe::container),
            Codec.floatRange(0, Float.MAX_VALUE).optionalFieldOf("experience", 0F).forGetter(MokaRecipe::experience),
            Codec.intRange(1, Short.MAX_VALUE).optionalFieldOf("cookingtime", 200).forGetter(MokaRecipe::time)
    ).apply(instance, MokaRecipe::new));

    private static final StreamCodec<RegistryFriendlyByteBuf, MokaRecipe> STREAM = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, MokaRecipe::group,
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list(MokaEntity.INPUTS)), MokaRecipe::ingredients,
            ItemStack.STREAM_CODEC, MokaRecipe::result,
            ItemStack.OPTIONAL_STREAM_CODEC, MokaRecipe::container,
            ByteBufCodecs.FLOAT, MokaRecipe::experience,
            ByteBufCodecs.VAR_INT, MokaRecipe::time,
            MokaRecipe::new
    );

    static final RecipeSerializer<MokaRecipe> SERIALIZER = new RecipeSerializer<>() {
        @Override
        public MapCodec<MokaRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, MokaRecipe> streamCodec() {
            return STREAM;
        }
    };

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return input.ingredientCount() == ingredients.size() && input.stackedContents().canCraft(this, null);
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        var list = NonNullList.<Ingredient>create();
        list.addAll(ingredients);
        return list;
    }

    @Override
    public boolean canCraftInDimensions(int x, int y) {
        return x * y >= ingredients.size();
    }

    @Override
    public String getGroup() {
        return group;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public ItemStack getToastSymbol() {
        return MokaPot.ITEM.getDefaultInstance();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<?> getType() {
        return MokaPot.RECIPE;
    }
}
