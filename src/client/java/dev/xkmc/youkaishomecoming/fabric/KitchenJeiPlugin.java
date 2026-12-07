package dev.xkmc.youkaishomecoming.fabric;

import dev.xkmc.youkaishomecoming.fabric.client.MokaScreen;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableAnimated;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.ItemLike;
import vectorwing.farmersdelight.common.registry.ModBlocks;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class KitchenJeiPlugin implements IModPlugin {
    private static final RecipeType<MokaRecipe> MOKA = type("moka", MokaRecipe.class);
    private static final RecipeType<KettleRecipe> KETTLE = type("kettle", KettleRecipe.class);
    private static final RecipeType<DryingRecipe> RACK = type("drying_rack", DryingRecipe.class);
    private static final RecipeType<Steamer.SteamingRecipe> STEAM = type("steaming", Steamer.SteamingRecipe.class);
    private static final RecipeType<FermentationRecipe> FERMENT = type("ferment", FermentationRecipe.class);
    private static final RecipeType<CuisineRecipe> CUISINE = type("cuisine", CuisineRecipe.class);
    private static final RecipeType<IronPotRecipe> COOKING = type("cooking", IronPotRecipe.class);

    private static <T> RecipeType<T> type(String name, Class<T> recipe) {
        return RecipeType.create(YoukaisHomecoming.MOD_ID, name, recipe);
    }

    @Override public ResourceLocation getPluginUid() { return id("main"); }

    @Override public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new MokaCategory(gui), new KettleCategory(gui),
                new HeatedCategory<>(gui, RACK, "rack", item("drying_rack")),
                new HeatedCategory<>(gui, STEAM, "steam", item("steamer_rack")),
                new FermentCategory(gui), new CuisineCategory(gui), new PotCookingCategory(gui));
    }

    @Override public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        var recipes = level.getRecipeManager();
        register(registration, recipes, MOKA, MokaPot.RECIPE);
        register(registration, recipes, KETTLE, Kettle.RECIPE);
        register(registration, recipes, RACK, HomecomingFood.DRYING_RECIPE);
        register(registration, recipes, STEAM, Steamer.RECIPE);
        register(registration, recipes, FERMENT, FermentationTank.RECIPE);
        register(registration, recipes, CUISINE, CuisineBoard.RECIPE);
        register(registration, recipes, COOKING, IronCookware.RECIPE);
    }

    private static <I extends RecipeInput, T extends Recipe<I>> void register(IRecipeRegistration registration,
            RecipeManager recipes, RecipeType<T> category, net.minecraft.world.item.crafting.RecipeType<T> source) {
        registration.addRecipes(category, recipes.getAllRecipesFor(source).stream().map(RecipeHolder::value).toList());
    }

    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(MokaPot.ITEM, MOKA);
        registration.addRecipeCatalyst(Kettle.ITEM, KETTLE);
        registration.addRecipeCatalyst(item("drying_rack"), RACK);
        registration.addRecipeCatalyst(item("steamer_pot"), STEAM);
        registration.addRecipeCatalyst(item("steamer_rack"), STEAM);
        registration.addRecipeCatalyst(item("fermentation_tank"), FERMENT);
        registration.addRecipeCatalyst(CuisineBoard.ITEM, CUISINE);
        registration.addRecipeCatalyst(ModBlocks.STOVE.get(), MOKA, KETTLE);
        for (String vessel : List.of("small_iron_pot", "short_iron_pot", "stockpot"))
            registration.addRecipeCatalyst(item(vessel), COOKING);
    }

    @Override public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addRecipeClickArea(MokaScreen.class, 89, 25, 24, 17, MOKA);
    }

    @Override public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(new MokaTransfer());
    }

    private static ItemLike item(String name) { return BuiltInRegistries.ITEM.get(id(name)); }
    private static ResourceLocation texture(String name) { return id("textures/gui/" + name + ".png"); }

    private static void ingredients(IRecipeLayoutBuilder builder, List<Ingredient> inputs) {
        for (int i = 0; i < inputs.size(); i++) builder.addInputSlot(6 + i % 2 * 18, 2 + i / 2 * 18).addIngredients(inputs.get(i));
    }

    private static Component cookTime(int ticks) {
        return Component.translatable("gui.jei.category.smelting.time.seconds", ticks / 20);
    }

    private abstract static class Category<T> implements IRecipeCategory<T> {
        private final RecipeType<T> type;
        private final Component title;
        private final IDrawable icon;
        private final int width;
        private final int height;
        private final IDrawable background;

        Category(IGuiHelper gui, RecipeType<T> type, String key, ItemLike icon, int width, int height) {
            this(gui, type, key, icon, width, height, null);
        }

        Category(IGuiHelper gui, RecipeType<T> type, String key, ItemLike icon, int width, int height, IDrawable background) {
            this.type = type;
            this.title = Component.translatable("youkaishomecoming.jei." + key);
            this.icon = gui.createDrawableItemStack(icon.asItem().getDefaultInstance());
            this.width = width;
            this.height = height;
            this.background = background;
        }

        @Override public RecipeType<T> getRecipeType() { return type; }
        @Override public Component getTitle() { return title; }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return width; }
        @Override public int getHeight() { return height; }
        @Override public void draw(T recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
            if (background != null) background.draw(graphics, 0, 0);
        }
    }

    private static final class MokaCategory extends Category<MokaRecipe> {
        private final IDrawable heat;
        private final IDrawable arrow;

        MokaCategory(IGuiHelper gui) {
            super(gui, MOKA, "moka", MokaPot.ITEM, 116, 56, gui.createDrawable(texture("moka"), 29, 16, 116, 56));
            heat = gui.createDrawable(texture("moka"), 176, 0, 17, 15);
            arrow = gui.drawableBuilder(texture("moka"), 176, 15, 38, 17)
                    .buildAnimated(200, IDrawableAnimated.StartDirection.LEFT, false);
        }

        @Override public void setRecipe(IRecipeLayoutBuilder builder, MokaRecipe recipe, IFocusGroup focus) {
            ingredients(builder, recipe.ingredients());
            builder.addSlot(RecipeIngredientRole.RENDER_ONLY, 92, 11).addItemStack(recipe.result());
            if (!recipe.container().isEmpty()) builder.addInputSlot(60, 38).addItemStack(recipe.container());
            builder.addOutputSlot(92, 38).addItemStack(recipe.result());
        }

        @Override public void draw(MokaRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
            super.draw(recipe, slots, graphics, mouseX, mouseY);
            arrow.draw(graphics, 45, 11);
            heat.draw(graphics, 15, 41);
        }

        @Override public List<Component> getTooltipStrings(MokaRecipe recipe, IRecipeSlotsView slots, double mouseX, double mouseY) {
            if (mouseX < 45 || mouseX >= 83 || mouseY < 11 || mouseY >= 28) return List.of();
            var time = cookTime(recipe.time());
            return recipe.experience() > 0
                    ? List.of(time, Component.translatable("gui.jei.category.smelting.experience", recipe.experience())) : List.of(time);
        }
    }

    private static final class KettleCategory extends Category<KettleRecipe> {
        KettleCategory(IGuiHelper gui) {
            super(gui, KETTLE, "kettle", Kettle.ITEM, 116, 56, gui.createDrawable(texture("kettle"), 29, 16, 116, 56));
        }

        @Override public void setRecipe(IRecipeLayoutBuilder builder, KettleRecipe recipe, IFocusGroup focus) {
            ingredients(builder, recipe.input());
            var output = builder.addOutputSlot(92, 11);
            if (recipe.result().fluid() instanceof KitchenFluid tea) {
                output.addItemStack(new ItemStack(tea.drink(), servings(recipe.result())));
            } else output.addFluidStack(recipe.result().fluid(), recipe.result().droplets());
        }
    }

    private static final class HeatedCategory<T extends AbstractCookingRecipe> extends Category<T> {

        HeatedCategory(IGuiHelper gui, RecipeType<T> type, String key, ItemLike station) {
            super(gui, type, key, station, 82, 44);
        }

        @Override public void setRecipe(IRecipeLayoutBuilder builder, T recipe, IFocusGroup focus) {
            builder.addInputSlot(1, 1).setStandardSlotBackground().addIngredients(recipe.getIngredients().getFirst());
            builder.addOutputSlot(61, 9).setOutputSlotBackground().addItemStack(recipe.getResultItem(registries()));
        }

        @Override public void createRecipeExtras(mezz.jei.api.gui.widgets.IRecipeExtrasBuilder builder, T recipe, IFocusGroup focus) {
            builder.addAnimatedRecipeArrow(recipe.getCookingTime() > 0 ? recipe.getCookingTime() : 200).setPosition(26, 7);
            builder.addAnimatedRecipeFlame(300).setPosition(1, 20);
        }

        @Override public void draw(T recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
            var font = Minecraft.getInstance().font;
            var time = cookTime(recipe.getCookingTime() > 0 ? recipe.getCookingTime() : 200);
            graphics.drawString(font, time, getWidth() - font.width(time), getHeight() - 10, 0x808080, false);
        }
    }

    private static RegistryAccess registries() { return Minecraft.getInstance().level.registryAccess(); }

    private static int servings(KettleRecipe.Output output) {
        return (int) Math.max(1, output.droplets() / KitchenFluid.BOTTLE);
    }

    private static final class FermentCategory extends Category<FermentationRecipe> {
        FermentCategory(IGuiHelper gui) {
            super(gui, FERMENT, "ferment", item("fermentation_tank"), 144, 54,
                    gui.createDrawable(texture("ferment"), 0, 0, 144, 54));
        }

        @Override public void setRecipe(IRecipeLayoutBuilder builder, FermentationRecipe recipe, IFocusGroup focus) {
            int input = 0;
            for (var ingredient : recipe.ingredients()) {
                builder.addInputSlot(1 + input % 3 * 18, 1 + input / 3 * 18).addIngredients(ingredient);
                input++;
            }
            int fluidX = 1 + input % 3 * 18, fluidY = 1 + input / 3 * 18;
            if (recipe.inputFluid().isPresent()) {
                var liquid = recipe.inputFluid().orElseThrow();
                builder.addInputSlot(fluidX, fluidY).addFluidStack(liquid.fluid(), liquid.droplets());
            } else recipe.inputFluidTag().ifPresent(tag -> {
                var fluids = registries().registryOrThrow(Registries.FLUID).getTag(TagKey.create(Registries.FLUID, tag));
                long amount = recipe.outputFluid().map(KettleRecipe.Output::droplets).orElse(FluidConstants.BUCKET);
                fluids.filter(set -> set.size() > 0).ifPresent(values -> {
                    var slot = builder.addInputSlot(fluidX, fluidY);
                    values.forEach(value -> slot.addFluidStack(value.value(), amount));
                });
            });

            int output = 0;
            for (var stack : recipe.results()) {
                builder.addOutputSlot(91 + output % 3 * 18, 1 + output / 3 * 18).addItemStack(stack);
                output++;
            }
            int outputX = 91 + output % 3 * 18, outputY = 1 + output / 3 * 18;
            recipe.outputFluid().ifPresent(liquid -> {
                var slot = builder.addOutputSlot(outputX, outputY);
                if (liquid.fluid() instanceof KitchenFluid drink) {
                    int servings = servings(liquid);
                    slot.addItemStack(new ItemStack(drink.drink(), servings));
                    builder.addInputSlot(64, 1).addItemStack(new ItemStack(drink.container(), servings));
                    builder.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).addFluidStack(liquid.fluid(), liquid.droplets());
                } else slot.addFluidStack(liquid.fluid(), liquid.droplets());
            });
        }
    }

    private static final class CuisineCategory extends Category<CuisineRecipe> {
        private final IDrawable hand;
        private final IDrawable arrow;

        CuisineCategory(IGuiHelper gui) {
            super(gui, CUISINE, "cuisine", CuisineBoard.ITEM, 152, 36);
            hand = gui.drawableBuilder(texture("hand"), 0, 0, 16, 16).setTextureSize(32, 16).build();
            arrow = gui.getRecipeArrow();
        }

        @Override public void setRecipe(IRecipeLayoutBuilder builder, CuisineRecipe recipe, IFocusGroup focus) {
            int width = layout(recipe, (ingredient, x, y) -> {
                if (!ingredient.isEmpty()) builder.addInputSlot(x, y).setStandardSlotBackground().addIngredients(ingredient);
            });
            builder.addOutputSlot(86 + width * 9, 10).setOutputSlotBackground().addItemStack(recipe.result());
        }

        @Override public void draw(CuisineRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
            int width = layout(recipe, (ingredient, x, y) -> {
                if (ingredient.isEmpty()) hand.draw(graphics, x, y);
            });
            arrow.draw(graphics, (width + 5) * 9 + 7, (36 - arrow.getHeight()) / 2);
        }

        private int layout(CuisineRecipe recipe, IngredientPosition draw) {
            var base = new ArrayList<>(recipe.baseIngredients());
            var toppings = new ArrayList<>(recipe.getIngredients());
            if (recipe.base().equals(id("sushi")) || recipe.base().equals(id("gunkan")))
                toppings.add(Math.min(toppings.size(), recipe.ordered().size()), Ingredient.EMPTY);
            if (base.size() + toppings.size() <= 5) {
                base.addAll(toppings);
                toppings = base;
                base = new ArrayList<>();
            }
            while (!base.isEmpty() && !toppings.isEmpty() && toppings.getFirst().isEmpty())
                toppings.addFirst(base.removeLast());
            while (base.size() > 5 && toppings.size() < 5) toppings.addFirst(base.removeLast());
            while (toppings.size() > 5 && base.size() < 5) base.add(toppings.removeFirst());
            row(base, 1, draw);
            row(toppings, base.isEmpty() ? 10 : 19, draw);
            return Math.min(5, Math.max(base.size(), toppings.size()));
        }

        private void row(List<Ingredient> ingredients, int y, IngredientPosition draw) {
            int x = 1 + Math.max(0, 5 - ingredients.size()) * 9;
            for (var ingredient : ingredients) {
                draw.show(ingredient, x, y);
                x += 18;
            }
        }

        private interface IngredientPosition {
            void show(Ingredient ingredient, int x, int y);
        }
    }

    private static final class PotCookingCategory extends Category<IronPotRecipe> {
        PotCookingCategory(IGuiHelper gui) {
            super(gui, COOKING, "cooking", item("short_iron_pot"), 152, 36);
        }

        @Override public void setRecipe(IRecipeLayoutBuilder builder, IronPotRecipe recipe, IFocusGroup focus) {
            var inputs = new ArrayList<List<ItemStack>>();
            for (var input : recipe.input()) {
                var stacks = Arrays.stream(input.hintItems()).map(ItemStack::copy).toList();
                var same = inputs.stream().filter(existing -> existing.size() == stacks.size()
                        && java.util.stream.IntStream.range(0, stacks.size()).allMatch(i ->
                        ItemStack.isSameItemSameComponents(existing.get(i), stacks.get(i)))).findFirst();
                if (same.isPresent()) same.orElseThrow().forEach(stack -> stack.grow(1));
                else inputs.add(stacks);
            }
            int count = inputs.size();
            int width = count <= 5 ? count : (count + 1) / 2;
            for (int index = 0; index < count; index++) {
                int row = index / width;
                int rowSize = row == 0 ? width : count - width;
                int x = 1 + (5 - rowSize) * 9 + index % width * 18;
                int y = count <= 5 ? 10 : 1 + row * 18;
                builder.addInputSlot(x, y).setStandardSlotBackground().addItemStacks(inputs.get(index));
            }
            builder.addOutputSlot(131 - (5 - width) * 9, 10).setOutputSlotBackground().addItemStack(recipe.result());
        }
    }

    private static final class MokaTransfer implements IRecipeTransferInfo<MokaMenu, MokaRecipe> {
        @Override public Class<MokaMenu> getContainerClass() { return MokaMenu.class; }
        @Override public Optional<MenuType<MokaMenu>> getMenuType() { return Optional.of(MokaPot.MENU); }
        @Override public RecipeType<MokaRecipe> getRecipeType() { return MOKA; }
        @Override public boolean canHandle(MokaMenu menu, MokaRecipe recipe) { return true; }

        @Override public List<Slot> getRecipeSlots(MokaMenu menu, MokaRecipe recipe) {
            var slots = new ArrayList<>(menu.slots.subList(0, recipe.ingredients().size()));
            if (!recipe.container().isEmpty()) slots.add(menu.getSlot(MokaEntity.CONTAINER_SLOT));
            return slots;
        }

        @Override public List<Slot> getInventorySlots(MokaMenu menu, MokaRecipe recipe) {
            return menu.slots.subList(MokaEntity.SIZE, menu.slots.size());
        }
    }
}
