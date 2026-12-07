package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public final class IronPotEntity extends BlockEntity {
    private final IronCookware.Vessel vessel;
    private final SimpleContainer ingredients = new SimpleContainer(12) {
        @Override public int getMaxStackSize() { return 1; }
        @Override public void setChanged() { super.setChanged(); sync(); }
        @Override public boolean canPlaceItem(int slot, ItemStack stack) { return tryAdd(stack, false); }
    };
    private int progress;
    private int total;
    private int clientProgress;
    private UUID cook;

    IronPotEntity(IronCookware.Vessel vessel, BlockPos pos, BlockState state) {
        super(vessel.entity, pos, state);
        this.vessel = vessel;
    }

    public SimpleContainer inventory() { return ingredients; }
    public List<ItemStack> overlayItems() { return List.copyOf(ingredients.getItems()); }
    public float surfaceHeight() { return (float) vessel.shape.max(net.minecraft.core.Direction.Axis.Y) - 1F / 16; }
    public Component status() {
        int elapsed = level != null && level.isClientSide ? clientProgress : progress;
        if (total == 0 || elapsed == 0) return null;
        return Component.translatable("youkaishomecoming.cooking_progress", Math.round(elapsed * 100F / total) + "%")
                .withStyle(ChatFormatting.GRAY);
    }

    public List<ItemStack[]> hints() {
        if (level == null || status() != null) return List.of();
        var contents = new IronPotRecipe.Input(vessel.item, contents(), false);
        var hints = new ArrayList<ItemStack[]>();
        for (var entry : level.getRecipeManager().getAllRecipesFor(IronCookware.RECIPE)) {
            var remaining = entry.value().remainingInputs(contents);
            if (remaining == null) continue;
            for (var input : remaining) {
                var items = input.hintItems();
                if (items.length != 0) hints.add(items);
            }
        }
        return hints;
    }

    boolean tryAdd(ItemStack stack, boolean insert) {
        if (stack.isEmpty() || level == null || ingredients.getItems().stream().noneMatch(ItemStack::isEmpty)) return false;
        var added = new java.util.ArrayList<>(contents());
        added.add(stack.copyWithCount(1));
        var input = new IronPotRecipe.Input(vessel.item, added, false);
        var recipes = level.getRecipeManager();
        if (recipes.getRecipeFor(IronCookware.RECIPE, input, level).isEmpty()
                && recipes.getRecipeFor(IronCookware.SOUP, input, level).isEmpty()) return false;
        return !insert || ingredients.addItem(stack.copyWithCount(1)).isEmpty();
    }

    List<ItemStack> contents() { return ingredients.getItems().stream().filter(stack -> !stack.isEmpty()).toList(); }

    void setCook(ServerPlayer player) {
        cook = player.getUUID();
        setChanged();
    }

    public record SoupLayer(ResourceLocation sprite, int color, int time) {
        private static final SoupLayer WATER = new SoupLayer(YoukaisHomecoming.id("block/bowl/soup/water"), -1, 0);

        public int colorWithAlpha(float opacity) {
            return (color & 0xffffff) | ((int) ((color >>> 24) * opacity) << 24);
        }
    }
    public record Topping(ItemStack item, float amount) {}
    public record Soup(SoupLayer current, SoupLayer next, float progress, List<Topping> toppings) {}

    public Soup soup(float partialTick) {
        var items = contents();
        var input = new IronPotRecipe.Input(vessel.item, items, true);
        var recipes = level == null || items.isEmpty() ? List.<RecipeHolder<SoupBaseRecipe>>of()
                : level.getRecipeManager().getRecipesFor(IronCookware.SOUP, input, level);
        int time = level != null && level.isClientSide ? clientProgress : progress;
        int nextTime = recipes.stream().mapToInt(recipe -> recipe.value().time()).filter(tick -> tick > time).min().orElse(time);
        var current = bestSoup(recipes, time);
        var next = bestSoup(recipes, nextTime);
        var currentLayer = layer(current);
        var nextLayer = layer(next);
        boolean transition = !currentLayer.equals(nextLayer);
        float fraction = transition ? Math.clamp((time + partialTick - currentLayer.time) / (nextLayer.time - currentLayer.time), 0F, 1F) : 0;
        var currentItems = visibleIngredients(items, current);
        var nextItems = transition ? visibleIngredients(items, next) : currentItems;
        var toppings = new ArrayList<Topping>(items.size());
        for (int index = 0; index < items.size(); index++) {
            if (currentItems.get(index).isEmpty()) continue;
            toppings.add(new Topping(items.get(index), nextItems.get(index).isEmpty() ? 1 - fraction : 1));
        }
        return new Soup(currentLayer, transition ? nextLayer : null, fraction, toppings);
    }

    private static SoupBaseRecipe bestSoup(List<RecipeHolder<SoupBaseRecipe>> recipes, int time) {
        return recipes.stream().filter(recipe -> recipe.value().time() <= time)
                .min(Comparator.<RecipeHolder<SoupBaseRecipe>>comparingInt(recipe -> -recipe.value().input().size())
                        .thenComparing(RecipeHolder::id)).map(RecipeHolder::value).orElse(null);
    }

    private static SoupLayer layer(SoupBaseRecipe recipe) {
        return recipe == null ? SoupLayer.WATER : new SoupLayer(recipe.id().withPrefix("block/bowl/soup/"), recipe.color(), recipe.time());
    }

    private static List<ItemStack> visibleIngredients(List<ItemStack> items, SoupBaseRecipe recipe) {
        if (recipe == null) return items;
        var visible = new ArrayList<>(items);
        for (var ingredient : recipe.input()) {
            for (int index = 0; index < visible.size(); index++) {
                if (!visible.get(index).isEmpty() && ingredient.test(visible.get(index))) {
                    visible.set(index, ItemStack.EMPTY);
                    break;
                }
            }
        }
        return visible;
    }

    void tick() {
        if (level == null || !KitchenHeat.isHeated(level, worldPosition)) return;
        if (level.isClientSide) {
            if (total > 0) clientProgress = Math.min(clientProgress + 1, total);
            if (level.getGameTime() % 2 == 0 && level.random.nextFloat() < 0.3F) KitchenHeat.steam(level, worldPosition, surfaceHeight(), 0.35);
            return;
        }
        var input = new IronPotRecipe.Input(vessel.item, contents(), true);
        var recipe = level.getRecipeManager().getRecipeFor(IronCookware.RECIPE, input, level).map(RecipeHolder::value).orElse(null);
        if (recipe == null) {
            if (progress != 0 || total != 0) {
                progress = total = 0;
                sync();
            }
            return;
        }
        total = recipe.time();
        progress++;
        if (progress < total) {
            setChanged();
            if (progress == 1 || progress % 10 == 0) sync();
            return;
        }
        ingredients.clearContent();
        var result = recipe.assemble(input, level.registryAccess());
        if (result.getItem() instanceof BlockItem item) {
            var target = item.getBlock().defaultBlockState();
            if (target.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
                target = target.setValue(BlockStateProperties.HORIZONTAL_FACING, getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING));
            }
            level.setBlockAndUpdate(worldPosition, target);
        } else {
            progress = total = 0;
            Block.popResource(level, worldPosition.above(), result);
            sync();
        }
        if (cook != null && level instanceof ServerLevel server && server.getPlayerByUUID(cook) instanceof ServerPlayer player
                && player.isAlive()) IronCookware.COOKED.award(player);
        cook = null;
        setChanged();
    }

    void dropUnused() {
        if (level == null || level.isClientSide) return;
        for (var stack : contents()) {
            if (!CondimentFlasks.isFlask(stack) && stack.getItem().getCraftingRemainingItem() == null) {
                Block.popResource(level, worldPosition.above(), stack);
            }
        }
        ingredients.clearContent();
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, ingredients.getItems(), registries);
        tag.putInt("Progress", progress);
        tag.putInt("Total", total);
        if (cook != null) tag.putUUID("Cook", cook);
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        cook = tag.hasUUID("Cook") ? tag.getUUID("Cook") : null;
        for (int index = 0; index < ingredients.getContainerSize(); index++) ingredients.removeItemNoUpdate(index);
        if (tag.contains("auto-serial", Tag.TAG_COMPOUND) && !tag.contains("Total")) {
            var legacy = tag.getCompound("auto-serial");
            LegacySaveData.loadItems(legacy, "items", ingredients, registries);
            total = Math.max(0, legacy.getInt("totalTime"));
            progress = Math.clamp(legacy.getInt("recipeProgress"), 0, total);
            clientProgress = progress;
            return;
        }
        ContainerHelper.loadAllItems(tag, ingredients.getItems(), registries);
        total = Math.max(0, tag.getInt("Total"));
        progress = Math.clamp(tag.getInt("Progress"), 0, total);
        clientProgress = progress;
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveWithoutMetadata(registries); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
