package dev.xkmc.youkaishomecoming.fabric;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.recipe.handler.StandardRecipeHandler;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.material.Fluids;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class KitchenEmiPlugin implements EmiPlugin {
    @Override public void register(EmiRegistry registry) {
        if (Minecraft.getInstance().level == null) return;
        var access = Minecraft.getInstance().level.registryAccess();
        var stove = EmiStack.of(vectorwing.farmersdelight.common.registry.ModBlocks.STOVE.get());
        register(registry, MokaPot.RECIPE, "moka_pot", List.of(EmiStack.of(MokaPot.ITEM), stove), recipe -> {
            var inputs = new ArrayList<>(items(recipe.ingredients()));
            if (!recipe.container().isEmpty()) inputs.add(EmiStack.of(recipe.container()));
            return new Contents(inputs, List.of(EmiStack.of(recipe.result())), recipe.time(), null, recipe.ingredients().size());
        });
        registry.addRecipeHandler(MokaPot.MENU, new MokaRecipeTransfer());
        register(registry, Kettle.RECIPE, "kettle", List.of(EmiStack.of(Kettle.ITEM), stove), recipe -> {
            var inputs = new ArrayList<>(items(recipe.input()));
            inputs.add(EmiStack.of(Fluids.WATER, recipe.result().droplets()));
            return new Contents(inputs, List.of(fluid(recipe.result())), recipe.time(), null);
        });
        register(registry, HomecomingFood.DRYING_RECIPE, "drying_rack", List.of(item("drying_rack")), recipe ->
                new Contents(items(recipe.getIngredients()), List.of(EmiStack.of(recipe.getResultItem(access))), recipe.getCookingTime(), null));
        register(registry, Steamer.RECIPE, "steaming", List.of(item("steamer_pot"), item("steamer_rack")), recipe ->
                new Contents(items(recipe.getIngredients()), List.of(EmiStack.of(recipe.getResultItem(access))), recipe.getCookingTime(), null));
        register(registry, FermentationTank.RECIPE, "ferment", List.of(item("fermentation_tank")), recipe -> {
            var inputs = new ArrayList<>(items(recipe.ingredients()));
            recipe.inputFluid().ifPresent(liquid -> inputs.add(fluid(liquid)));
            recipe.inputFluidTag().ifPresent(tag -> inputs.add(EmiIngredient.of(TagKey.create(Registries.FLUID, tag),
                    recipe.outputFluid().map(KettleRecipe.Output::droplets).orElse(FluidConstants.BUCKET))));
            var outputs = new ArrayList<>(recipe.results().stream().map(EmiStack::of).toList());
            recipe.outputFluid().ifPresent(liquid -> outputs.add(fluid(liquid)));
            return new Contents(inputs, outputs, recipe.time(), null);
        });
        register(registry, CuisineBoard.RECIPE, "cuisine", List.of(EmiStack.of(CuisineBoard.ITEM)), recipe -> {
            var inputs = new ArrayList<>(items(recipe.baseIngredients()));
            inputs.addAll(items(recipe.ordered()));
            inputs.addAll(items(recipe.unordered()));
            return new Contents(inputs, List.of(EmiStack.of(recipe.result())), 0, "cuisine." + recipe.kind().name().toLowerCase(java.util.Locale.ROOT));
        });
        var pots = List.of(item("small_iron_pot"), item("short_iron_pot"), item("stockpot"));
        register(registry, IronCookware.RECIPE, "pot_cooking", pots, recipe ->
                new Contents(potIngredients(recipe.input()), List.of(EmiStack.of(recipe.result())), recipe.time(), null));
        register(registry, IronCookware.SOUP, "soup_base", pots, recipe ->
                new Contents(potIngredients(recipe.input()), List.of(), recipe.time(), "soup_base"));
        register(registry, WoodBasin.RECIPE, "basin", List.of(item("wood_basin")), recipe ->
                new Contents(items(List.of(recipe.input())), List.of(fluid(recipe.output())), 0, null));
    }

    public static boolean openMokaRecipes() {
        for (var category : EmiApi.getRecipeManager().getCategories()) {
            if (category.getId().equals(id("moka_pot"))) {
                EmiApi.displayRecipeCategory(category);
                return true;
            }
        }
        return false;
    }

    private static <I extends RecipeInput, T extends Recipe<I>> void register(EmiRegistry registry, RecipeType<T> type, String id,
                                                        List<EmiStack> stations, Function<T, Contents> describe) {
        var recipes = registry.getRecipeManager().getAllRecipesFor(type);
        if (recipes.isEmpty()) return;
        var category = new EmiRecipeCategory(id(id), stations.getFirst());
        registry.addCategory(category);
        stations.forEach(station -> registry.addWorkstation(category, station));
        for (var recipe : recipes) registry.addRecipe(new KitchenDisplay(category, recipe.id(), describe.apply(recipe.value())));
    }

    private static List<EmiIngredient> items(List<Ingredient> ingredients) {
        return ingredients.stream().map(EmiIngredient::of).toList();
    }

    private static List<EmiIngredient> potIngredients(List<IronPotRecipe.InputItem> ingredients) {
        return ingredients.stream().map(input -> input.ingredient().map(EmiIngredient::of).orElseGet(() ->
                EmiStack.of(BuiltInRegistries.FLUID.get(input.fluid().orElseThrow()), CondimentFlasks.SERVING))).toList();
    }

    private static EmiStack fluid(KettleRecipe.Output output) { return EmiStack.of(output.fluid(), output.droplets()); }
    private static EmiStack item(String name) { return EmiStack.of(BuiltInRegistries.ITEM.get(id(name))); }

    private record Contents(List<EmiIngredient> inputs, List<EmiStack> outputs, int ticks, String note, int cookingInputs) {
        Contents(List<EmiIngredient> inputs, List<EmiStack> outputs, int ticks, String note) {
            this(inputs, outputs, ticks, note, 0);
        }
    }


    private static final class MokaRecipeTransfer implements StandardRecipeHandler<MokaMenu> {
        @Override public List<Slot> getInputSources(MokaMenu menu) {
            var sources = new ArrayList<>(getCraftingSlots(menu));
            sources.add(menu.getSlot(MokaEntity.CONTAINER_SLOT));
            sources.addAll(menu.slots.subList(MokaEntity.SIZE, menu.slots.size()));
            return sources;
        }

        @Override public List<Slot> getCraftingSlots(MokaMenu menu) {
            return menu.slots.subList(0, MokaEntity.INPUTS);
        }

        @Override public List<Slot> getCraftingSlots(EmiRecipe recipe, MokaMenu menu) {
            var slots = new ArrayList<>(getCraftingSlots(menu).subList(0, ((KitchenDisplay) recipe).cookingInputs));
            if (slots.size() < recipe.getInputs().size()) slots.add(menu.getSlot(MokaEntity.CONTAINER_SLOT));
            return slots;
        }

        @Override public Slot getOutputSlot(MokaMenu menu) { return menu.getSlot(MokaEntity.OUTPUT_SLOT); }

        @Override public boolean supportsRecipe(EmiRecipe recipe) {
            return recipe instanceof KitchenDisplay display && display.cookingInputs > 0;
        }
    }

    private static final class KitchenDisplay extends BasicEmiRecipe {
        private final Contents contents;
        private final int cookingInputs;

        KitchenDisplay(EmiRecipeCategory category, ResourceLocation id, Contents contents) {
            super(category, id, 152, 12 + Math.max(Math.max(2, (contents.inputs().size() + 4) / 5), (contents.outputs().size() + 1) / 2) * 18
                    + (contents.note() == null ? 0 : 11));
            this.contents = contents;
            cookingInputs = contents.cookingInputs();
            inputs = contents.inputs();
            outputs = contents.outputs();
        }

        @Override public void addWidgets(WidgetHolder widgets) {
            for (int index = 0; index < inputs.size(); index++) widgets.addSlot(inputs.get(index), index % 5 * 18, index / 5 * 18);
            if (contents.ticks() > 0) widgets.addFillingArrow(92, 2, Math.min(Integer.MAX_VALUE / 50, contents.ticks()) * 50);
            else widgets.addTexture(dev.emi.emi.api.render.EmiTexture.EMPTY_ARROW, 92, 2);
            for (int index = 0; index < outputs.size(); index++)
                widgets.addSlot(outputs.get(index), 116 + index % 2 * 18, index / 2 * 18).recipeContext(this);
            if (contents.ticks() > 0) widgets.addText(Component.translatable("youkaishomecoming.emi.seconds",
                    Float.toString(contents.ticks() / 20F)), 91, 22, 0x404040, false);
            if (contents.note() != null) widgets.addText(Component.translatable("youkaishomecoming.emi." + contents.note()),
                    0, (height - 10), 0x404040, false);
        }
    }
}
