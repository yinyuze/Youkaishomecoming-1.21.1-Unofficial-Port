package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class WoodBasinEntity extends BlockEntity {
    public static final long CAPACITY = FluidConstants.BUCKET / 2;
    private final SimpleContainer items = new SimpleContainer(1) {
        @Override public void setChanged() { super.setChanged(); sync(); }
    };
    private final Tank tank = new Tank();
    private final RecipeManager.CachedCheck<SingleRecipeInput, BasinRecipe> recipes = RecipeManager.createCheck(WoodBasin.RECIPE);

    WoodBasinEntity(BlockPos pos, BlockState state) {
        super(WoodBasin.ENTITY, pos, state);
    }

    public SimpleContainer inventory() { return items; }
    public SingleVariantStorage<FluidVariant> tank() { return tank; }

    void press() {
        if (!(level instanceof ServerLevel server) || items.isEmpty()) return;
        var input = items.getItem(0);
        var recipe = recipes.getRecipeFor(new SingleRecipeInput(input), server).orElse(null);
        if (recipe == null) return;
        var liquid = recipe.value().output();
        try (var transaction = Transaction.openOuter()) {
            if (tank.insert(FluidVariant.of(liquid.fluid()), liquid.droplets(), transaction) != liquid.droplets()) return;
            transaction.commit();
        }
        var crushed = items.removeItem(0, 1);
        var center = worldPosition.getCenter();
        server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, crushed), center.x, worldPosition.getY() + 0.25,
                center.z, 10, 0.1, 0, 0.1, 0.05);
        server.playSound(null, worldPosition, SoundEvents.SLIME_SQUISH, SoundSource.BLOCKS, 0.7F, 2);
    }

    void dump() {
        if (level instanceof ServerLevel) {
            Containers.dropContents(level, worldPosition.above(), items);
            items.clearContent();
        }
    }

    private void sync() {
        setChanged();
        if (level instanceof ServerLevel) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items.getItems(), registries);
        if (!tank.isResourceBlank()) {
            FluidVariant.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), tank.getResource())
                    .result().ifPresent(value -> tag.put("Fluid", value));
            tag.putLong("Amount", tank.getAmount());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.removeItemNoUpdate(0);
        if (tag.contains("auto-serial", Tag.TAG_COMPOUND) && !tag.contains("Items")) {
            var legacy = tag.getCompound("auto-serial");
            LegacySaveData.loadItems(legacy, "items", items, registries);
            var liquid = legacy.getList("fluids", Tag.TAG_COMPOUND).getCompound(0);
            tank.load(LegacySaveData.fluid(liquid), LegacySaveData.droplets(liquid));
            return;
        }
        ContainerHelper.loadAllItems(tag, items.getItems(), registries);
        var variant = tag.contains("Fluid") ? FluidVariant.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE),
                tag.get("Fluid")).result().orElse(FluidVariant.blank()) : FluidVariant.blank();
        tank.load(variant, tag.getLong("Amount"));
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveWithoutMetadata(registries); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    private final class Tank extends SingleVariantStorage<FluidVariant> {
        @Override protected FluidVariant getBlankVariant() { return FluidVariant.blank(); }
        @Override protected long getCapacity(FluidVariant variant) { return CAPACITY; }
        @Override protected void onFinalCommit() { sync(); }

        void load(FluidVariant contents, long stored) {
            amount = contents.isBlank() ? 0 : Math.clamp(stored, 0, CAPACITY);
            variant = amount == 0 ? FluidVariant.blank() : contents;
        }
    }
}
