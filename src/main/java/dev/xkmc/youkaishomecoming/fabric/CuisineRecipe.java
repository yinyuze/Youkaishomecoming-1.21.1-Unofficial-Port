package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

public record CuisineRecipe(ResourceLocation base, List<Ingredient> ordered, List<Ingredient> unordered,
                            ItemStack result, Kind kind) implements Recipe<CuisineRecipe.Input> {
    private static final Codec<List<Ingredient>> INGREDIENTS = Ingredient.CODEC_NONEMPTY.listOf(0, 12);
    private static final StreamCodec<RegistryFriendlyByteBuf, List<Ingredient>> INGREDIENT_STREAM =
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list(12));

    public enum Kind {
        ORDERED, MIXED, UNORDERED, FIXED;

        private final RecipeSerializer<CuisineRecipe> serializer = switch (this.name()) {
            case "MIXED" -> new KitchenRecipeSerializer<>(RecordCodecBuilder.mapCodec(builder -> builder.group(
                    ResourceLocation.CODEC.fieldOf("base").forGetter(CuisineRecipe::base),
                    INGREDIENTS.fieldOf("first").forGetter(CuisineRecipe::ordered),
                    INGREDIENTS.fieldOf("second").forGetter(CuisineRecipe::unordered),
                    ItemStack.STRICT_CODEC.fieldOf("result").forGetter(CuisineRecipe::result)
            ).apply(builder, (base, first, second, result) -> new CuisineRecipe(base, first, second, result, this))), stream());
            case "FIXED" -> new KitchenRecipeSerializer<>(RecordCodecBuilder.mapCodec(builder -> builder.group(
                    ResourceLocation.CODEC.fieldOf("base").forGetter(CuisineRecipe::base),
                    ItemStack.STRICT_CODEC.fieldOf("result").forGetter(CuisineRecipe::result)
            ).apply(builder, (base, result) -> new CuisineRecipe(base, List.of(), List.of(), result, this))), stream());
            default -> new KitchenRecipeSerializer<>(RecordCodecBuilder.mapCodec(builder -> builder.group(
                    ResourceLocation.CODEC.fieldOf("base").forGetter(CuisineRecipe::base),
                    INGREDIENTS.fieldOf("input").forGetter(recipe -> recipe.kind().name().equals("ORDERED") ? recipe.ordered() : recipe.unordered()),
                    ItemStack.STRICT_CODEC.fieldOf("result").forGetter(CuisineRecipe::result)
            ).apply(builder, (base, input, result) -> name().equals("ORDERED")
                    ? new CuisineRecipe(base, input, List.of(), result, this)
                    : new CuisineRecipe(base, List.of(), input, result, this))), stream());
        };

        private StreamCodec<RegistryFriendlyByteBuf, CuisineRecipe> stream() {
            return StreamCodec.composite(ResourceLocation.STREAM_CODEC, CuisineRecipe::base,
                    INGREDIENT_STREAM, CuisineRecipe::ordered, INGREDIENT_STREAM, CuisineRecipe::unordered,
                    ItemStack.STREAM_CODEC, CuisineRecipe::result,
                    (base, first, second, result) -> new CuisineRecipe(base, first, second, result, this));
        }

        RecipeSerializer<CuisineRecipe> serializer() {
            return serializer;
        }
    }

    public record Input(ResourceLocation base, List<ItemStack> items, boolean complete) implements RecipeInput {
        @Override public ItemStack getItem(int slot) { return items.get(slot); }
        @Override public int size() { return items.size(); }
        @Override public boolean isEmpty() { return false; }
    }

    List<Ingredient> baseIngredients() {
        if (!base.getNamespace().equals(YoukaisHomecoming.MOD_ID)) return List.of(Ingredient.of(BuiltInRegistries.ITEM.get(base)));
        var rice = Ingredient.of(TagKey.create(Registries.ITEM, YoukaisHomecoming.id("cuisine/cooked_rice")));
        var kelp = Ingredient.of(TagKey.create(Registries.ITEM, YoukaisHomecoming.id("cuisine/dried_kelp")));
        return switch (base.getPath()) {
            case "sushi" -> List.of(rice);
            case "gunkan" -> List.of(rice, kelp);
            case "hosomaki" -> List.of(kelp, rice);
            case "futomaki" -> List.of(kelp, rice, rice);
            case "california" -> List.of(rice, rice, kelp);
            case "tutu_congee" -> List.of(Ingredient.of(Items.BAMBOO), commonIngredient("grains/rice"));
            case "rice_powder_pork" -> List.of(Ingredient.of(Items.BAMBOO),
                    Ingredient.of(TagKey.create(Registries.ITEM, YoukaisHomecoming.id("soybean"))),
                    commonIngredient("foods/raw_pork"), commonIngredient("grains/rice"));
            case "kaguya_hime" -> List.of(Ingredient.of(Items.BAMBOO), commonIngredient("vegetables/carrot"),
                    commonIngredient("mushrooms/brown"), commonIngredient("vegetables/onion"), commonIngredient("grains/rice"));
            default -> List.of(Ingredient.of(BuiltInRegistries.ITEM.get(base)));
        };
    }

    private static Ingredient commonIngredient(String path) {
        return Ingredient.of(TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path)));
    }

    @Override
    public boolean matches(Input input, Level level) {
        int total = ordered.size() + unordered.size();
        if (!base.equals(input.base()) || input.size() > total || input.complete() && input.size() != total) return false;
        return remaining(input.items()) != null;
    }

    List<Ingredient> hints(List<ItemStack> items) {
        if (items.size() < ordered.size()) return List.of(ordered.get(items.size()));
        var remain = remaining(items);
        return remain == null ? List.of() : remain;
    }

    private List<Ingredient> remaining(List<ItemStack> items) {
        for (int i = 0; i < Math.min(items.size(), ordered.size()); i++) {
            if (!ordered.get(i).test(items.get(i))) return null;
        }
        var remain = new ArrayList<>(unordered);
        for (int i = ordered.size(); i < items.size(); i++) {
            var stack = items.get(i);
            boolean matched = false;
            for (int j = 0; j < remain.size(); j++) {
                if (!remain.get(j).test(stack)) continue;
                remain.remove(j);
                matched = true;
                break;
            }
            if (!matched) return null;
        }
        return remain;
    }

    @Override public ItemStack assemble(Input input, HolderLookup.Provider access) { return result.copy(); }
    @Override public ItemStack getResultItem(HolderLookup.Provider access) { return result; }
    @Override public boolean canCraftInDimensions(int width, int height) { return false; }
    @Override public boolean isSpecial() { return true; }
    @Override public ItemStack getToastSymbol() { return CuisineBoard.ITEM.getDefaultInstance(); }
    @Override public RecipeType<?> getType() { return CuisineBoard.RECIPE; }
    @Override public RecipeSerializer<?> getSerializer() { return kind.serializer(); }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        var ingredients = NonNullList.<Ingredient>create();
        ingredients.addAll(ordered);
        ingredients.addAll(unordered);
        return ingredients;
    }
}
