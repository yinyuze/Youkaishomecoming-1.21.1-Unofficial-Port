package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class KettleEntity extends BlockEntity {
    private static final int MAX_HEAT = 1000;
    private static final String PACKED = "Kettle";
    private final SimpleContainer items = new SimpleContainer(4) {
        @Override public int getMaxStackSize() { return 1; }
        @Override public void setChanged() { super.setChanged(); sync(); }
    };
    private final Tank tank = new Tank();
    private final RecipeManager.CachedCheck<CraftingInput, KettleRecipe> recipes = RecipeManager.createCheck(Kettle.RECIPE);
    private int heat;
    private int progress;
    private int total;
    private @Nullable ResourceLocation recipeId;

    KettleEntity(BlockPos pos, BlockState state) {
        super(Kettle.ENTITY, pos, state);
    }

    SimpleContainer inventory() { return items; }
    public SingleVariantStorage<FluidVariant> tank() { return tank; }
    public int heat() { return heat; }
    public int progress() { return progress; }
    public boolean hasContents() { return !items.isEmpty() || !tank.isResourceBlank(); }

    boolean addIngredient(ItemStack stack) {
        return items.addItem(stack.copyWithCount(1)).isEmpty();
    }

    void dump() {
        if (level instanceof ServerLevel) {
            Containers.dropContents(level, worldPosition.above(), items);
            items.clearContent();
        }
    }

    public List<ItemStack> overlayItems() {
        var result = new ArrayList<>(items.getItems());
        if (tank.getResource().getFluid() instanceof KitchenFluid drink) {
            result.add(new ItemStack(drink.drink(), (int) (tank.getAmount() / KitchenFluid.BOTTLE)));
        } else if (!tank.isResourceBlank()) {
            result.add(ItemStack.EMPTY);
        }
        return result;
    }

    public @Nullable Component status() {
        if (!isWater()) return null;
        if (progress > 0 && total > 0) {
            return Component.translatable("youkaishomecoming.brewing_progress", Math.round(100F * progress / total) + "%").withStyle(ChatFormatting.GRAY);
        }
        return Component.translatable("youkaishomecoming.heat_progress", heat / 10 + "%").withStyle(ChatFormatting.GRAY);
    }

    private boolean isWater() {
        return tank.getResource().getFluid().is(FluidTags.WATER);
    }

    void tick() {
        if (!(level instanceof ServerLevel server)) return;
        int previousHeat = heat;
        if (isWater()) {
            int limit = (int) (tank.getAmount() / (FluidConstants.BUCKET / MAX_HEAT));
            heat = Math.min(heat + (KitchenHeat.isHeated(server, worldPosition) ? 1 : 0), limit);
        } else {
            heat = 0;
        }
        if (heat != previousHeat) {
            setChanged();
            if (heat % 10 == 0) sync();
        }

        var input = CraftingInput.of(2, 2, items.getItems());
        var recipe = input.isEmpty() ? null : recipes.getRecipeFor(input, server).orElse(null);
        if (recipe == null || !recipe.id().equals(recipeId)) {
            if (recipeId != null || recipe != null) {
                recipeId = recipe == null ? null : recipe.id();
                total = recipe == null ? 0 : recipe.value().time();
                progress = 0;
                sync();
            }
        }
        if (recipe == null) return;
        total = recipe.value().time();
        int before = progress;
        if (heat >= MAX_HEAT && isWater() && tank.getAmount() == FluidConstants.BUCKET) {
            progress++;
        } else if (progress > 0) {
            progress--;
        }
        if (progress >= total) {
            var result = recipe.value().result();
            items.clearContent();
            tank.restore(FluidVariant.of(result.fluid()), result.droplets());
            heat = progress = total = 0;
            recipeId = null;
            sync();
        } else if (progress != before) {
            setChanged();
            if (progress % 5 == 0) sync();
        }
    }

    ItemStack pack() {
        var stack = Kettle.ITEM.getDefaultInstance();
        if (level != null) {
            var data = new CompoundTag();
            saveContents(data, level.registryAccess());
            data.putInt("Heat", heat);
            var root = new CompoundTag();
            root.put(PACKED, data);
            CustomData.set(DataComponents.CUSTOM_DATA, stack, root);
        }
        return stack;
    }

    void unpack(ItemStack stack) {
        if (level == null) return;
        var data = packedData(stack);
        loadContents(data, level.registryAccess());
        heat = Math.clamp(data.getInt("Heat"), 0, MAX_HEAT);
        sync();
    }

    static Optional<Item> packedDrink(ItemStack stack, @Nullable HolderLookup.Provider access) {
        if (access == null) return Optional.empty();
        return readFluid(packedData(stack), access).result().map(FluidVariant::getFluid)
                .filter(KitchenFluid.class::isInstance).map(KitchenFluid.class::cast).map(KitchenFluid::drink);
    }

    private static CompoundTag packedData(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompound(PACKED);
    }

    private void sync() {
        setChanged();
        if (level instanceof ServerLevel) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    private void saveContents(CompoundTag tag, HolderLookup.Provider access) {
        ContainerHelper.saveAllItems(tag, items.getItems(), access);
        if (!tank.isResourceBlank()) {
            FluidVariant.CODEC.encodeStart(access.createSerializationContext(NbtOps.INSTANCE), tank.getResource())
                    .result().ifPresent(encoded -> tag.put("Fluid", encoded));
            tag.putLong("Amount", tank.getAmount());
        }
    }

    private static com.mojang.serialization.DataResult<FluidVariant> readFluid(CompoundTag tag, HolderLookup.Provider access) {
        return tag.contains("Fluid") ? FluidVariant.CODEC.parse(access.createSerializationContext(NbtOps.INSTANCE), tag.get("Fluid"))
                : com.mojang.serialization.DataResult.success(FluidVariant.blank());
    }

    private void loadContents(CompoundTag tag, HolderLookup.Provider access) {
        for (int i = 0; i < items.getContainerSize(); i++) items.removeItemNoUpdate(i);
        ContainerHelper.loadAllItems(tag, items.getItems(), access);
        tank.restore(readFluid(tag, access).result().orElse(FluidVariant.blank()), tag.getLong("Amount"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider access) {
        super.saveAdditional(tag, access);
        saveContents(tag, access);
        tag.putInt("Heat", heat);
        tag.putInt("Progress", progress);
        tag.putInt("Total", total);
        if (recipeId != null) tag.putString("Recipe", recipeId.toString());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider access) {
        super.loadAdditional(tag, access);
        if (tag.contains("auto-serial", Tag.TAG_COMPOUND) && !tag.contains("Total")) {
            var legacy = tag.getCompound("auto-serial");
            for (int i = 0; i < items.getContainerSize(); i++) items.removeItemNoUpdate(i);
            LegacySaveData.loadItems(legacy, "items", items, access);
            var liquid = legacy.getList("fluids", Tag.TAG_COMPOUND).getCompound(0);
            tank.restore(LegacySaveData.fluid(liquid), LegacySaveData.droplets(liquid));
            total = Math.max(0, legacy.getInt("totalTime"));
            progress = Math.clamp(legacy.getInt("recipeProgress"), 0, total);
            heat = Math.clamp(legacy.getInt("heat"), 0, MAX_HEAT);
            recipeId = ResourceLocation.tryParse(legacy.getString("recipeId"));
            return;
        }
        loadContents(tag, access);
        heat = Math.clamp(tag.getInt("Heat"), 0, MAX_HEAT);
        total = Math.max(0, tag.getInt("Total"));
        progress = Math.clamp(tag.getInt("Progress"), 0, total);
        recipeId = ResourceLocation.tryParse(tag.getString("Recipe"));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider access) {
        return saveWithoutMetadata(access);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private final class Tank extends SingleVariantStorage<FluidVariant> {
        @Override protected FluidVariant getBlankVariant() { return FluidVariant.blank(); }
        @Override protected long getCapacity(FluidVariant variant) { return FluidConstants.BUCKET; }
        @Override protected void onFinalCommit() {
            if (!isWater()) heat = 0;
            else heat = Math.min(heat, (int) (getAmount() / (FluidConstants.BUCKET / MAX_HEAT)));
            sync();
        }

        void restore(FluidVariant fluid, long stored) {
            amount = fluid.isBlank() ? 0 : Math.clamp(stored, 0, FluidConstants.BUCKET);
            variant = amount == 0 ? FluidVariant.blank() : fluid;
        }
    }
}
