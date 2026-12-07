package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

final class DryingRecipe extends AbstractCookingRecipe {
    DryingRecipe(String group, CookingBookCategory category, Ingredient ingredient, ItemStack result, float experience, int time) {
        super(HomecomingFood.DRYING_RECIPE, group, category, ingredient, result, experience, time);
    }

    @Override
    public ItemStack getToastSymbol() {
        return HomecomingFood.DRYING_RACK.asItem().getDefaultInstance();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return HomecomingFood.DRYING_SERIALIZER;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }
}
