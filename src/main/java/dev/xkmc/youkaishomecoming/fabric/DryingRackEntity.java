package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class DryingRackEntity extends BlockEntity {
    public static final int SLOT_COUNT = 4;
    private final int[] elapsed = new int[SLOT_COUNT];
    private final int[] duration = new int[SLOT_COUNT];
    private final List<Slot> slots = List.of(new Slot(0), new Slot(1), new Slot(2), new Slot(3));
    private final Storage<ItemVariant> input = new CombinedStorage<>(slots);
    private final RecipeManager.CachedCheck<SingleRecipeInput, DryingRecipe> recipes =
            RecipeManager.createCheck(HomecomingFood.DRYING_RECIPE);

    DryingRackEntity(BlockPos pos, BlockState state) {
        super(HomecomingFood.DRYING_RACK_ENTITY, pos, state);
    }

    Storage<ItemVariant> input() {
        return input;
    }

    public ItemStack stackInSlot(int index) {
        var slot = slots.get(index);
        return slot.isResourceBlank() ? ItemStack.EMPTY : slot.variant.toStack((int) slot.amount);
    }

    boolean accepts(ItemStack stack) {
        return slots.stream().anyMatch(Slot::isResourceBlank) && findRecipe(stack) != null;
    }

    boolean insert(ItemStack stack) {
        try (var transaction = Transaction.openOuter()) {
            if (input.insert(ItemVariant.of(stack), 1, transaction) == 0) return false;
            transaction.commit();
            return true;
        }
    }

    private @Nullable DryingRecipe findRecipe(ItemStack stack) {
        if (level == null || stack.isEmpty()) return null;
        return recipes.getRecipeFor(new SingleRecipeInput(stack), level).map(holder -> holder.value()).orElse(null);
    }

    static void tick(Level level, BlockPos pos, BlockState state, DryingRackEntity rack) {
        if (!level.canSeeSky(pos) || !level.isDay() || level.isRainingAt(pos)) return;
        boolean worked = false;
        for (var slot : rack.slots) {
            if (slot.isResourceBlank()) continue;
            int index = slot.index;
            if (rack.elapsed[index] < rack.duration[index]) {
                rack.elapsed[index]++;
                worked = true;
            }
            if (rack.elapsed[index] < rack.duration[index]) continue;
            var stack = rack.stackInSlot(index);
            var recipe = rack.findRecipe(stack);
            var result = recipe == null ? stack : recipe.assemble(new SingleRecipeInput(stack), level.registryAccess());
            if (!result.isItemEnabled(level.enabledFeatures())) continue;
            slot.load(ItemStack.EMPTY);
            rack.elapsed[index] = 0;
            rack.duration[index] = 0;
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), result);
            rack.inventoryChanged();
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(state));
        }
        if (worked) rack.setChanged();
    }

    int signal() {
        int count = (int) slots.stream().filter(slot -> !slot.isResourceBlank()).count();
        return count == 0 ? 0 : 1 + 14 * count / SLOT_COUNT;
    }

    void dropContents() {
        if (level != null && !level.isClientSide) Containers.dropContents(level, worldPosition, stacks());
    }

    private NonNullList<ItemStack> stacks() {
        var stacks = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
        for (int i = 0; i < SLOT_COUNT; i++) stacks.set(i, stackInSlot(i));
        return stacks;
    }

    private void inventoryChanged() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        var items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        int[] times = tag.getIntArray("CookingTimes");
        int[] totals = tag.getIntArray("CookingTotalTimes");
        for (int i = 0; i < SLOT_COUNT; i++) {
            slots.get(i).load(items.get(i));
            elapsed[i] = i < times.length ? Math.max(0, times[i]) : 0;
            duration[i] = i < totals.length ? Math.max(0, totals[i]) : 0;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, stacks(), registries);
        tag.putIntArray("CookingTimes", elapsed);
        tag.putIntArray("CookingTotalTimes", duration);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return ContainerHelper.saveAllItems(new CompoundTag(), stacks(), registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private final class Slot extends SingleVariantStorage<ItemVariant> {
        private final int index;

        private Slot(int index) {
            this.index = index;
        }

        @Override
        protected ItemVariant getBlankVariant() {
            return ItemVariant.blank();
        }

        @Override
        protected long getCapacity(ItemVariant resource) {
            return 1;
        }

        @Override
        protected boolean canInsert(ItemVariant resource) {
            return level != null && !level.isClientSide && findRecipe(resource.toStack()) != null;
        }

        @Override
        protected boolean canExtract(ItemVariant resource) {
            return false;
        }

        @Override
        protected void onFinalCommit() {
            var recipe = findRecipe(stackInSlot(index));
            duration[index] = recipe == null ? 0 : recipe.getCookingTime();
            elapsed[index] = 0;
            inventoryChanged();
        }

        private void load(ItemStack stack) {
            variant = ItemVariant.of(stack);
            amount = stack.getCount();
        }
    }
}
