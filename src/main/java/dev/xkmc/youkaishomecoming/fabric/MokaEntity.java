package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class MokaEntity extends BlockEntity implements ExtendedScreenHandlerFactory<BlockPos> {
    public static final int INPUTS = 4;
    public static final int MEAL_SLOT = 4;
    public static final int CONTAINER_SLOT = 5;
    public static final int OUTPUT_SLOT = 6;
    public static final int SIZE = 7;
    private final PotInventory inventory = new PotInventory();
    private final Map<ResourceLocation, Integer> recipesUsed = new LinkedHashMap<>();
    private final RecipeManager.CachedCheck<CraftingInput, MokaRecipe> recipes = RecipeManager.createCheck(MokaPot.RECIPE);
    private ItemStack container = ItemStack.EMPTY;
    private int progress;
    private int total;
    private @Nullable ResourceLocation current;
    private @Nullable Component name;

    MokaEntity(BlockPos pos, BlockState state) {
        super(MokaPot.ENTITY, pos, state);
    }

    public SimpleContainer inventory() {
        return inventory;
    }

    public ItemStack meal() {
        return inventory.getItem(MEAL_SLOT);
    }

    public ItemStack servingContainer() {
        if (meal().isEmpty()) return ItemStack.EMPTY;
        return container.isEmpty() ? remainder(meal()) : container;
    }

    public int progress() {
        return progress;
    }

    public int total() {
        return total;
    }

    public boolean isHeated() {
        return level != null && KitchenHeat.isHeated(level, worldPosition);
    }

    boolean canServe(ItemStack stack) {
        return !stack.isEmpty() && !meal().isEmpty() && ItemStack.isSameItem(servingContainer(), stack);
    }

    ItemStack serve(ItemStack stack) {
        if (!canServe(stack)) return ItemStack.EMPTY;
        stack.shrink(1);
        return inventory.removeItem(MEAL_SLOT, 1);
    }

    static void tick(Level level, BlockPos pos, BlockState state, MokaEntity pot) {
        pot.cook(level);
    }

    private void cook(Level level) {
        var input = inputs();
        if (!input.isEmpty() && isHeated()) {
            var match = recipes.getRecipeFor(input, level).orElse(null);
            if (match != null && canCook(match.value())) heat(match, input, level);
            else reset();
        } else if (progress > 0) {
            progress = Math.max(0, progress - 2);
            setChanged();
        }
        if (!meal().isEmpty()) fillOutput();
    }

    private CraftingInput inputs() {
        return CraftingInput.of(2, 2, List.of(inventory.getItem(0), inventory.getItem(1),
                inventory.getItem(2), inventory.getItem(3)));
    }

    private boolean canCook(MokaRecipe recipe) {
        var result = recipe.result();
        var meal = meal();
        return meal.isEmpty() || ItemStack.isSameItemSameComponents(meal, result)
                && ItemStack.isSameItemSameComponents(container, recipe.container())
                && meal.getCount() + result.getCount() <= result.getMaxStackSize();
    }

    private void heat(RecipeHolder<MokaRecipe> match, CraftingInput input, Level level) {
        if (!match.id().equals(current)) {
            current = match.id();
            progress = 0;
        }
        var recipe = match.value();
        total = recipe.time();
        progress++;
        setChanged();
        if (progress < total) return;

        var result = recipe.assemble(input, level.registryAccess());
        if (!result.isItemEnabled(level.enabledFeatures())) {
            reset();
            return;
        }
        container = recipe.container().copy();
        inventory.setItem(MEAL_SLOT, result.copyWithCount(meal().getCount() + result.getCount()));
        recipesUsed.merge(match.id(), 1, Integer::sum);
        for (int i = 0; i < INPUTS; i++) {
            var ingredient = inventory.getItem(i);
            if (ingredient.isEmpty()) continue;
            var remainder = remainder(ingredient);
            if (remainder.isEmpty() && ingredient.is(Items.POTION)) {
                remainder = Items.GLASS_BOTTLE.getDefaultInstance();
            }
            if (!remainder.isEmpty()) ejectRemainder(level, remainder);
            inventory.removeItem(i, 1);
        }
        progress = 0;
    }

    private static ItemStack remainder(ItemStack stack) {
        var item = stack.getItem().getCraftingRemainingItem();
        return item == null ? ItemStack.EMPTY : item.getDefaultInstance();
    }

    private void ejectRemainder(Level level, ItemStack stack) {
        var direction = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).getCounterClockWise();
        double x = worldPosition.getX() + 0.5 + direction.getStepX() * 0.25;
        double z = worldPosition.getZ() + 0.5 + direction.getStepZ() * 0.25;
        var item = new ItemEntity(level, x, worldPosition.getY() + 0.7, z, stack,
                direction.getStepX() * 0.08, 0.25, direction.getStepZ() * 0.08);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }

    private void reset() {
        if (progress != 0 || current != null) {
            progress = 0;
            current = null;
            setChanged();
        }
    }

    private void fillOutput() {
        var meal = meal();
        var output = inventory.getItem(OUTPUT_SLOT);
        if (!output.isEmpty() && !ItemStack.isSameItemSameComponents(output, meal)) return;
        var serving = servingContainer();
        var available = inventory.getItem(CONTAINER_SLOT);
        int amount = Math.min(meal.getCount(), meal.getMaxStackSize() - output.getCount());
        if (amount == 0) return;
        if (!serving.isEmpty()) {
            if (!canServe(available)) return;
            amount = Math.min(amount, available.getCount());
            inventory.removeItem(CONTAINER_SLOT, amount);
        }
        inventory.setItem(OUTPUT_SLOT, meal.copyWithCount(output.getCount() + amount));
        inventory.removeItem(MEAL_SLOT, amount);
    }

    static void animate(Level level, BlockPos pos, BlockState state, MokaEntity pot) {
        if (!pot.isHeated()) return;
        var random = level.random;
        if (random.nextFloat() < 0.2F) {
            level.addParticle(ParticleTypes.BUBBLE_POP, pos.getX() + 0.2 + random.nextDouble() * 0.6,
                    pos.getY() + 0.7, pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0, 0, 0);
        }
        if (random.nextFloat() < 0.05F) KitchenHeat.steam(level, pos, 0.5, 0.4);
    }

    void awardRecipes(Player player) {
        if (!(level instanceof ServerLevel server)) return;
        player.awardRecipes(grantExperience(server, player.position()));
    }

    private List<RecipeHolder<?>> grantExperience(ServerLevel server, Vec3 at) {
        var unlocked = new ArrayList<RecipeHolder<?>>();
        recipesUsed.forEach((id, count) -> server.getRecipeManager().byKey(id).ifPresent(holder -> {
            if (!(holder.value() instanceof MokaRecipe recipe)) return;
            unlocked.add(holder);
            float experience = count * recipe.experience();
            int whole = Mth.floor(experience);
            ExperienceOrb.award(server, at, whole + (server.random.nextFloat() < experience - whole ? 1 : 0));
        }));
        recipesUsed.clear();
        setChanged();
        return unlocked;
    }

    void dropLooseItems() {
        if (!(level instanceof ServerLevel server)) return;
        for (int slot = 0; slot < SIZE; slot++) {
            if (slot != MEAL_SLOT) {
                var stack = inventory.removeItemNoUpdate(slot);
                if (!stack.isEmpty()) Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
            }
        }
        grantExperience(server, Vec3.atCenterOf(worldPosition));
    }

    private void inventoryChanged() {
        setChanged();
        if (level instanceof ServerLevel) {
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public Component getDisplayName() {
        return name == null ? getBlockState().getBlock().getName() : name;
    }

    @Override
    public BlockPos getScreenOpeningData(ServerPlayer player) {
        return worldPosition;
    }

    @Override
    public MokaMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new MokaMenu(id, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        saveItems(tag, registries);
        tag.put("Container", container.saveOptional(registries));
        if (name != null) tag.putString("CustomName", Component.Serializer.toJson(name, registries));
        tag.putInt("Progress", progress);
        tag.putInt("Total", total);
        if (current != null) tag.putString("Recipe", current.toString());
        var usage = new CompoundTag();
        recipesUsed.forEach((id, count) -> usage.putInt(id.toString(), count));
        tag.put("RecipesUsed", usage);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        var items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        for (int slot = 0; slot < SIZE; slot++) inventory.getItems().set(slot, items.get(slot));
        container = ItemStack.parseOptional(registries, tag.getCompound("Container"));
        name = tag.contains("CustomName") ? parseCustomNameSafe(tag.getString("CustomName"), registries) : null;
        total = Mth.clamp(tag.getInt("Total"), 0, Short.MAX_VALUE);
        progress = Mth.clamp(tag.getInt("Progress"), 0, total);
        current = ResourceLocation.tryParse(tag.getString("Recipe"));
        recipesUsed.clear();
        var usage = tag.getCompound("RecipesUsed");
        for (var key : usage.getAllKeys()) {
            var id = ResourceLocation.tryParse(key);
            if (id != null && usage.getInt(key) > 0) recipesUsed.put(id, usage.getInt(key));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        var data = new CompoundTag();
        saveItems(data, registries);
        data.put("Container", container.saveOptional(registries));
        if (name != null) data.putString("CustomName", Component.Serializer.toJson(name, registries));
        return data;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput components) {
        super.applyImplicitComponents(components);
        name = components.get(DataComponents.CUSTOM_NAME);
        inventory.setItem(MEAL_SLOT, components.getOrDefault(MokaPot.MEAL, MokaPot.StoredStack.EMPTY).item().copy());
        container = components.getOrDefault(MokaPot.CONTAINER, MokaPot.StoredStack.EMPTY).item().copy();
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(DataComponents.CUSTOM_NAME, name);
        if (!meal().isEmpty()) {
            components.set(MokaPot.MEAL, new MokaPot.StoredStack(meal().copy()));
            var serving = servingContainer();
            if (!serving.isEmpty()) components.set(MokaPot.CONTAINER, new MokaPot.StoredStack(serving.copy()));
        }
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("CustomName");
        tag.remove("Items");
        tag.remove("Container");
    }

    private void saveItems(CompoundTag tag, HolderLookup.Provider registries) {
        ContainerHelper.saveAllItems(tag, inventory.getItems(), registries);
    }

    private final class PotInventory extends SimpleContainer implements WorldlyContainer {
        private static final int[] INSERT_SLOTS = {0, 1, 2, 3, CONTAINER_SLOT};
        private static final int[] EXTRACT_SLOTS = {OUTPUT_SLOT};

        private PotInventory() {
            super(SIZE);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            inventoryChanged();
        }

        @Override
        public int[] getSlotsForFace(Direction side) {
            return side == Direction.UP ? EXTRACT_SLOTS : INSERT_SLOTS;
        }

        @Override
        public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
            if (side == Direction.UP) return false;
            boolean serving = MokaMenu.isServingContainer(stack) || ItemStack.isSameItem(stack, servingContainer());
            return serving ? slot == CONTAINER_SLOT : slot < INPUTS;
        }

        @Override
        public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
            return side == Direction.UP && slot == OUTPUT_SLOT;
        }
    }
}
