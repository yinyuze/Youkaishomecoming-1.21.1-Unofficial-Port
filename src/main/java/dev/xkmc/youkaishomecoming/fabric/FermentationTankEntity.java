package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN;

public final class FermentationTankEntity extends BlockEntity {
    private final SimpleContainer items = new SimpleContainer(8) {
        @Override public int getMaxStackSize() { return 1; }
        @Override public void setChanged() { super.setChanged(); inputsChanged(); }
    };
    private final Tank tank = new Tank();
    private final RecipeManager.CachedCheck<FermentationRecipe.Input, FermentationRecipe> recipes =
            RecipeManager.createCheck(FermentationTank.RECIPE);
    private @Nullable RecipeManager lastManager;
    private @Nullable RecipeHolder<FermentationRecipe> activeRecipe;
    private boolean needsRecipeCheck = true;
    private int progress;
    private int total;
    private @Nullable ResourceLocation recipeId;

    FermentationTankEntity(BlockPos pos, BlockState state) {
        super(FermentationTank.ENTITY, pos, state);
    }

    public SimpleContainer inventory() { return items; }
    public SingleVariantStorage<FluidVariant> tank() { return tank; }
    public int progress() { return progress; }

    public @Nullable Component status() {
        return total == 0 ? null : Component.translatable("youkaishomecoming.fermenting_progress",
                Math.round(100F * progress / total) + "%").withStyle(ChatFormatting.GRAY);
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

    void dump() {
        if (level instanceof ServerLevel) {
            Containers.dropContents(level, worldPosition.above(), items);
            items.clearContent();
        }
    }

    void tick() {
        if (!(level instanceof ServerLevel server)) return;
        var manager = server.getRecipeManager();
        if (needsRecipeCheck || manager != lastManager) {
            needsRecipeCheck = false;
            lastManager = manager;
            var input = new FermentationRecipe.Input(CraftingInput.of(4, 2, items.getItems()), tank.getResource(), tank.getAmount());
            activeRecipe = recipes.getRecipeFor(input, server).orElse(null);
            var id = activeRecipe == null ? null : activeRecipe.id();
            if (!Objects.equals(recipeId, id)) progress = 0;
            recipeId = id;
            total = activeRecipe == null ? 0 : activeRecipe.value().time();
            progress = Math.min(progress, total);
            sync();
        }
        if (activeRecipe == null) return;
        var recipe = activeRecipe.value();
        int previous = progress;
        if (getBlockState().getValue(OPEN)) progress = Math.max(0, progress - 1);
        else progress++;
        if (progress >= total) {
            var drops = new ArrayList<ItemStack>();
            for (var ingredient : items.getItems()) {
                var remainder = ingredient.getItem().getCraftingRemainingItem();
                if (!ingredient.isEmpty() && remainder != null) drops.add(remainder.getDefaultInstance());
            }
            items.clearContent();
            for (var result : recipe.results()) putResult(result.copy());
            for (var remainder : drops) putResult(remainder);
            var liquid = recipe.outputFluid();
            if (liquid.isPresent()) tank.restore(FluidVariant.of(liquid.get().fluid()), liquid.get().droplets());
            else tank.restore(FluidVariant.blank(), 0);
            progress = total = 0;
            recipeId = null;
            server.setBlockAndUpdate(worldPosition, getBlockState().setValue(OPEN, true));
            sync();
        } else if (progress != previous) {
            setChanged();
            if (progress % 10 == 0) sync();
        }
    }

    private void putResult(ItemStack stack) {
        var remaining = items.addItem(stack);
        if (!remaining.isEmpty() && level != null) Block.popResource(level, worldPosition.above(), remaining);
    }

    private void inputsChanged() {
        needsRecipeCheck = true;
        sync();
    }

    private void sync() {
        setChanged();
        if (level instanceof ServerLevel) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider access) {
        super.saveAdditional(tag, access);
        ContainerHelper.saveAllItems(tag, items.getItems(), access);
        if (!tank.isResourceBlank()) {
            FluidVariant.CODEC.encodeStart(access.createSerializationContext(NbtOps.INSTANCE), tank.getResource())
                    .result().ifPresent(value -> tag.put("Fluid", value));
            tag.putLong("Amount", tank.getAmount());
        }
        tag.putInt("Progress", progress);
        tag.putInt("Total", total);
        if (recipeId != null) tag.putString("Recipe", recipeId.toString());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider access) {
        super.loadAdditional(tag, access);
        for (int i = 0; i < items.getContainerSize(); i++) items.removeItemNoUpdate(i);
        if (tag.contains("auto-serial", Tag.TAG_COMPOUND) && !tag.contains("Total")) {
            var legacy = tag.getCompound("auto-serial");
            LegacySaveData.loadItems(legacy, "items", items, access);
            var liquid = legacy.getList("fluids", Tag.TAG_COMPOUND).getCompound(0);
            tank.restore(LegacySaveData.fluid(liquid), LegacySaveData.droplets(liquid));
            total = Math.max(0, legacy.getInt("totalTime"));
            progress = Math.clamp(legacy.getInt("fermentationProgress"), 0, total);
            recipeId = ResourceLocation.tryParse(legacy.getString("recipeId"));
            needsRecipeCheck = true;
            return;
        }
        ContainerHelper.loadAllItems(tag, items.getItems(), access);
        var fluid = tag.contains("Fluid") ? FluidVariant.CODEC.parse(access.createSerializationContext(NbtOps.INSTANCE), tag.get("Fluid"))
                .result().orElse(FluidVariant.blank()) : FluidVariant.blank();
        tank.restore(fluid, tag.getLong("Amount"));
        total = Math.max(0, tag.getInt("Total"));
        progress = Math.clamp(tag.getInt("Progress"), 0, total);
        recipeId = ResourceLocation.tryParse(tag.getString("Recipe"));
        needsRecipeCheck = true;
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider access) { return saveWithoutMetadata(access); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    private final class Tank extends SingleVariantStorage<FluidVariant> {
        @Override protected FluidVariant getBlankVariant() { return FluidVariant.blank(); }
        @Override protected long getCapacity(FluidVariant fluid) { return FluidConstants.BUCKET; }
        @Override protected void onFinalCommit() { inputsChanged(); }

        void restore(FluidVariant fluid, long stored) {
            amount = fluid.isBlank() ? 0 : Math.clamp(stored, 0, FluidConstants.BUCKET);
            variant = amount == 0 ? FluidVariant.blank() : fluid;
        }
    }
}

