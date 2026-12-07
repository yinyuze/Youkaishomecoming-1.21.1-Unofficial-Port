package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class SteamerEntity extends BlockEntity {
    private static final int MAX_STACK_BLOCKS = 5;
    public static final int SLOTS_PER_RACK = 4;
    private final List<Slot> slots = new ArrayList<>(16);
    private final double[] upward = new double[4];
    private final double[] downward = new double[4];
    private final RecipeManager.CachedCheck<SingleRecipeInput, Steamer.SteamingRecipe> recipes =
            RecipeManager.createCheck(Steamer.RECIPE);

    SteamerEntity(BlockPos pos, BlockState state) {
        super(Steamer.ENTITY, pos, state);
        for (int i = 0; i < 16; i++) slots.add(new Slot(i));
    }

    public int rackCount() {
        return SteamerBlock.racks(getBlockState());
    }

    public int height() {
        return SteamerBlock.height(getBlockState());
    }

    public boolean hasWater() {
        var state = getBlockState();
        return state.hasProperty(SteamerBlock.WATER) && state.getValue(SteamerBlock.WATER);
    }

    public List<ItemStack> viewedItems(BlockHitResult hit, boolean all) {
        int start = all ? 0 : SteamerBlock.clickedRack(hit, getBlockState());
        if (start < 0 || start >= rackCount()) return List.of();
        var result = new ArrayList<ItemStack>();
        for (int layer = start; layer < (all ? rackCount() : start + 1); layer++) {
            for (int slot = 0; slot < SLOTS_PER_RACK; slot++) {
                var stack = item(layer, slot);
                if (all || !stack.isEmpty()) result.add(stack);
            }
        }
        return result;
    }

    public ItemStack item(int rack, int slot) {
        return slots.get(rack * SLOTS_PER_RACK + slot).stack();
    }

    boolean insertByHand(int rack, int preferred, Player player, ItemStack stack) {
        if (level == null || rack < 0 || rack >= rackCount() || stack.isEmpty() || !accepts(stack)) return false;
        int base = rack * SLOTS_PER_RACK;
        if (BambooMeals.usesWholeRack(stack)) {
            return rackEmpty(base) && put(slots.get(base), player, stack);
        }
        if (BambooMeals.usesWholeRack(slots.get(base).stack())) return false;
        if (preferred >= 0 && put(slots.get(base + preferred), player, stack)) return true;
        for (int i = 0; i < SLOTS_PER_RACK; i++) {
            if (i != preferred && put(slots.get(base + i), player, stack)) return true;
        }
        return false;
    }

    private boolean rackEmpty(int firstSlot) {
        for (int i = firstSlot; i < firstSlot + SLOTS_PER_RACK; i++) {
            if (!slots.get(i).isResourceBlank()) return false;
        }
        return true;
    }

    private boolean put(Slot slot, Player player, ItemStack stack) {
        if (!slot.isResourceBlank()) return false;
        if (level == null || level.isClientSide) return true;
        try (var transaction = Transaction.openOuter()) {
            if (slot.insert(ItemVariant.of(stack), 1, transaction) == 0) return false;
            transaction.commit();
        }
        slot.player = player.getUUID();
        stack.shrink(1);
        return true;
    }

    boolean takeByHand(int rack, int preferred, Player player) {
        if (level == null || rack < 0 || rack >= rackCount()) return false;
        int base = rack * SLOTS_PER_RACK;
        if (BambooMeals.usesWholeRack(slots.get(base).stack())) {
            return player.getMainHandItem().isEmpty() && take(slots.get(base), player);
        }
        if (preferred >= 0 && take(slots.get(base + preferred), player)) return true;
        if (preferred >= 0 && !player.isShiftKeyDown()) return false;
        for (int slot = SLOTS_PER_RACK - 1; slot >= 0; slot--) {
            if (take(slots.get(base + slot), player)) return true;
        }
        return false;
    }

    private boolean take(Slot slot, Player player) {
        if (slot.isResourceBlank()) return false;
        if (level != null && !level.isClientSide) {
            var item = slot.stack();
            slot.setStack(ItemStack.EMPTY);
            slot.reset();
            player.getInventory().placeItemBackInInventory(item);
            sync();
        }
        return true;
    }

    Storage<ItemVariant> columnStorage() {
        var root = findPot();
        if (root == null) return new CombinedStorage<>(activeSlots());
        var combined = new ArrayList<Slot>();
        for (var part : root.column()) combined.addAll(part.activeSlots());
        return new CombinedStorage<>(combined);
    }

    private List<Slot> activeSlots() {
        return slots.subList(0, rackCount() * SLOTS_PER_RACK);
    }

    private @Nullable SteamerEntity findPot() {
        if (level == null) return null;
        for (int i = 0; i < MAX_STACK_BLOCKS; i++) {
            if (!(level.getBlockEntity(worldPosition.below(i)) instanceof SteamerEntity part)) break;
            if (part.getBlockState().is(Steamer.POT)) return part;
        }
        return null;
    }

    private List<SteamerEntity> column() {
        var result = new ArrayList<SteamerEntity>();
        result.add(this);
        if (level != null) {
            for (int i = 1; i < MAX_STACK_BLOCKS; i++) {
                if (!(level.getBlockEntity(worldPosition.above(i)) instanceof SteamerEntity part)
                        || !part.getBlockState().is(Steamer.RACK)) break;
                result.add(part);
            }
        }
        return result;
    }

    static void tick(Level level, BlockPos pos, BlockState state, SteamerEntity steamer) {
        if (level.isClientSide) {
            steamer.animate(level, pos);
        } else if (state.is(Steamer.POT) && level instanceof ServerLevel server) {
            steamer.cook(server);
        }
    }

    private void cook(ServerLevel server) {
        var column = column();
        var layers = new ArrayList<Layer>(18);
        for (var part : column) {
            for (int i = 0; i < part.rackCount(); i++) layers.add(new Layer(part, i));
        }
        if (layers.isEmpty()) return;
        var top = column.getLast();
        boolean lid = SteamerBlock.capped(server, top.worldPosition, top.getBlockState());
        boolean heated = hasWater() && KitchenHeat.isHeated(server, worldPosition);
        for (int i = 0; i < layers.size(); i++) {
            var layer = layers.get(i);
            layer.setDown(i + 1 < layers.size() ? layers.get(i + 1).down() : lid ? layer.up() : 0);
        }
        for (int i = layers.size() - 1; i > 0; i--) layers.get(i).setUp(layers.get(i - 1).up());
        layers.getFirst().setUp(heated ? 20 : 0);
        for (int i = 0; i < layers.size(); i++) layers.get(i).cook(server, i + 1);
    }

    private record Layer(SteamerEntity block, int rack) {
        double up() { return block.upward[rack]; }
        double down() { return block.downward[rack]; }
        void setUp(double heat) { block.upward[rack] = heat; }
        void setDown(double heat) { block.downward[rack] = heat; }

        void cook(ServerLevel server, int height) {
            double heat = Math.max(0, up() * 0.01 + down() * 0.05);
            if (heat == 0) return;
            int used = 0;
            int base = rack * SLOTS_PER_RACK;
            for (int i = base; i < base + SLOTS_PER_RACK; i++) {
                var slot = block.slots.get(i);
                if (slot.steam(server, heat, height)) used += BambooMeals.usesWholeRack(slot.stack()) ? 10 : 1;
            }
            setUp(Math.max(0, up() - used * 0.01));
            setDown(Math.max(0, down() - used * 0.05));
        }
    }

    public @Nullable String diagnostic() {
        var root = findPot();
        if (root == null || level == null) return null;
        if (!KitchenHeat.isHeated(level, root.worldPosition)) return "no_heat";
        if (!root.hasWater()) return "no_water";
        var column = root.column();
        var top = column.getLast();
        if (level.getBlockState(top.worldPosition.above()).is(Steamer.RACK)) return "too_many";
        if (column.size() == 1 && root.rackCount() == 0) return "no_rack";
        return SteamerBlock.capped(level, top.worldPosition, top.getBlockState()) ? null : "no_cap";
    }

    private void animate(Level level, BlockPos pos) {
        var root = findPot();
        if (root == null || !root.hasWater() || !KitchenHeat.isHeated(level, root.worldPosition)) return;
        var random = level.random;
        if (level.getGameTime() % 2 == 0 && random.nextFloat() < (root == this ? 0.5F : 0.2F)) {
            KitchenHeat.steam(level, pos, 0.5, 0.6);
        }
        if (root == this && random.nextFloat() < 0.2F) {
            level.addParticle(ParticleTypes.BUBBLE_POP, pos.getX() + 0.2 + random.nextDouble() * 0.6,
                    pos.getY() + 0.7, pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0, 0, 0);
        }
    }

    void dropRacks(int first) {
        if (level == null || level.isClientSide) return;
        for (int i = first * SLOTS_PER_RACK; i < slots.size(); i++) {
            var slot = slots.get(i);
            if (!slot.isResourceBlank()) Block.popResource(level, worldPosition.above(), slot.stack());
            slot.setStack(ItemStack.EMPTY);
            slot.reset();
        }
        sync();
    }

    private boolean accepts(ItemStack stack) {
        return stack.has(net.minecraft.core.component.DataComponents.FOOD) || recipe(stack) != null;
    }

    private @Nullable RecipeHolder<Steamer.SteamingRecipe> recipe(ItemStack stack) {
        if (level == null || stack.isEmpty()) return null;
        return recipes.getRecipeFor(new SingleRecipeInput(stack), level).orElse(null);
    }

    private void sync() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    private CompoundTag inventoryTag(CompoundTag tag, HolderLookup.Provider registries) {
        var items = NonNullList.withSize(slots.size(), ItemStack.EMPTY);
        for (int i = 0; i < slots.size(); i++) items.set(i, slots.get(i).stack());
        return ContainerHelper.saveAllItems(tag, items, registries);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        inventoryTag(tag, registries);
        var processing = new CompoundTag();
        for (var slot : slots) {
            if (slot.isResourceBlank()) continue;
            var data = new CompoundTag();
            if (slot.recipe != null) data.putString("Recipe", slot.recipe.toString());
            if (slot.player != null) data.putUUID("Player", slot.player);
            data.putDouble("Progress", slot.progress);
            processing.put(Integer.toString(slot.index), data);
        }
        tag.put("Processing", processing);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("auto-serial", Tag.TAG_COMPOUND) && !tag.contains("Processing")) {
            var racks = tag.getCompound("auto-serial").getList("racks", Tag.TAG_COMPOUND);
            for (var slot : slots) {
                var rack = racks.getCompound(slot.index / SLOTS_PER_RACK);
                var data = rack.getList("list", Tag.TAG_COMPOUND).getCompound(slot.index % SLOTS_PER_RACK);
                slot.setStack(ItemStack.parseOptional(registries, data.getCompound("stack")));
                slot.reset();
                slot.recipe = ResourceLocation.tryParse(data.getString("id"));
                double progress = data.getDouble("progress");
                slot.progress = Double.isFinite(progress) ? Math.max(0, progress) : 0;
            }
            return;
        }
        var items = NonNullList.withSize(slots.size(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        var processing = tag.getCompound("Processing");
        for (var slot : slots) {
            slot.setStack(items.get(slot.index));
            slot.reset();
            var data = processing.getCompound(Integer.toString(slot.index));
            slot.recipe = data.contains("Recipe") ? ResourceLocation.tryParse(data.getString("Recipe")) : null;
            slot.player = data.hasUUID("Player") ? data.getUUID("Player") : null;
            double progress = data.getDouble("Progress");
            slot.progress = Double.isFinite(progress) ? Math.max(0, progress) : 0;
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return inventoryTag(new CompoundTag(), registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private final class Slot extends SingleVariantStorage<ItemVariant> {
        private final int index;
        private @Nullable ResourceLocation recipe;
        private @Nullable UUID player;
        private double progress;

        Slot(int index) {
            this.index = index;
        }

        boolean steam(ServerLevel server, double heat, int height) {
            var stack = stack();
            var current = recipe(stack);
            if (current == null) return false;
            if (!Objects.equals(current.id(), recipe)) {
                recipe = current.id();
                progress = 0;
            }
            progress += heat;
            setChanged();
            if (progress >= current.value().getCookingTime()) {
                var result = current.value().assemble(new SingleRecipeInput(stack), server.registryAccess());
                if (!result.isEmpty() && result.isItemEnabled(server.enabledFeatures())) {
                    var owner = player == null ? null : server.getServer().getPlayerList().getPlayer(player);
                    if (owner != null) Steamer.COOKED.cooked(owner, result, height);
                    setStack(result);
                    reset();
                    sync();
                }
            }
            return true;
        }

        ItemStack stack() {
            return isResourceBlank() ? ItemStack.EMPTY : variant.toStack((int) amount);
        }

        void setStack(ItemStack stack) {
            variant = ItemVariant.of(stack);
            amount = stack.getCount();
        }

        void reset() {
            recipe = null;
            progress = 0;
            player = null;
        }

        @Override
        protected ItemVariant getBlankVariant() { return ItemVariant.blank(); }

        @Override
        protected long getCapacity(ItemVariant resource) { return 1; }

        @Override
        protected boolean canInsert(ItemVariant resource) {
            if (!active() || resource.isBlank()) return false;
            var stack = resource.toStack();
            if (!accepts(stack)) return false;
            int base = index - index % SLOTS_PER_RACK;
            if (BambooMeals.usesWholeRack(stack)) return index == base && rackEmpty(base);
            return !BambooMeals.usesWholeRack(slots.get(base).stack());
        }

        @Override
        protected boolean canExtract(ItemVariant resource) {
            return active() && recipe(stack()) == null;
        }

        private boolean active() {
            return level != null && !level.isClientSide && !isRemoved() && index < rackCount() * SLOTS_PER_RACK;
        }

        @Override
        protected void onFinalCommit() {
            reset();
            sync();
        }
    }
}
