package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;
import java.util.Locale;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

public class KitchenRacks extends BaseEntityBlock {
    public enum Support implements StringRepresentable {
        GROUND, SUPPORTED, STACKED;
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    public static final EnumProperty<Support> SUPPORT = EnumProperty.create("support", Support.class);
    public static final Block INGREDIENT = block("oak_ingredient_rack", false);
    public static final Block SAUCE = block("oak_sauce_rack", true);
    public static final BlockEntityType<Rack> INGREDIENT_ENTITY = entity("ingredient_rack", INGREDIENT, false);
    public static final BlockEntityType<Rack> SAUCE_ENTITY = entity("sauce_rack", SAUCE, true);

    private static Block block(String name, boolean bottles) {
        return Registry.register(BuiltInRegistries.BLOCK, id(name), create(Properties.ofFullCopy(Blocks.OAK_PLANKS).noOcclusion(), bottles));
    }

    private static KitchenRacks create(Properties properties, boolean bottles) {
        return bottles ? new KitchenRacks(properties, true) : new KitchenRacks(properties, false) {
            @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> states) {
                super.createBlockStateDefinition(states);
                states.add(SUPPORT);
            }
        };
    }

    private static BlockEntityType<Rack> entity(String name, Block rack, boolean bottles) {
        return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(name),
                BlockEntityType.Builder.of((pos, state) -> new Rack(pos, state, bottles), rack).build(null));
    }

    static void register(List<Item> utensils) {
        for (var rack : List.of(INGREDIENT, SAUCE)) {
            utensils.add(Registry.register(BuiltInRegistries.ITEM, BuiltInRegistries.BLOCK.getKey(rack), new BlockItem(rack, new Item.Properties())));
        }
    }

    private final boolean bottles;

    private KitchenRacks(Properties properties, boolean bottles) {
        super(properties);
        this.bottles = bottles;
        var state = defaultBlockState().setValue(HORIZONTAL_FACING, Direction.NORTH);
        registerDefaultState(bottles ? state : state.setValue(SUPPORT, Support.GROUND));
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return simpleCodec(properties -> create(properties, bottles)); }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Rack(pos, state, bottles); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> states) { states.add(HORIZONTAL_FACING); }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        var state = defaultBlockState().setValue(HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
        return bottles ? state : support(state, context.getLevel(), context.getClickedPos().below());
    }

    @Override protected BlockState updateShape(BlockState state, Direction direction, BlockState adjacent, LevelAccessor level,
                                              BlockPos pos, BlockPos neighbor) {
        return !bottles && direction == Direction.DOWN ? support(state, level, neighbor)
                : super.updateShape(state, direction, adjacent, level, pos, neighbor);
    }

    private BlockState support(BlockState state, BlockGetter level, BlockPos below) {
        var base = level.getBlockState(below);
        if (base.is(this)) return state.setValue(SUPPORT, Support.STACKED);
        var shape = base.getShape(level, below);
        return state.setValue(SUPPORT, shape.isEmpty() || shape.max(Direction.Axis.Y) < 1 ? Support.SUPPORTED : Support.GROUND);
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        var facing = state.getValue(HORIZONTAL_FACING);
        if (bottles) return Shapes.or(oriented(facing, 0, 0, 10, 16, 1, 15), oriented(facing, 1, 11, 12, 15, 12, 15),
                oriented(facing, 0, 0, 15, 16, 16, 16));
        var bottom = state.getValue(SUPPORT) == Support.STACKED ? oriented(facing, 0, 0, 8, 16, 1, 16) : box(0, 0, 0, 16, 1, 16);
        return Shapes.or(bottom, oriented(facing, 0, 8, 8, 16, 9, 16), oriented(facing, 0, 1, 15, 16, 5, 16),
                oriented(facing, 0, 9, 15, 16, 13, 16));
    }

    private static VoxelShape oriented(Direction facing, int x0, int y0, int z0, int x1, int y1, int z1) {
        return switch (facing) {
            case NORTH -> box(x0, y0, z0, x1, y1, z1);
            case SOUTH -> box(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0);
            case EAST -> box(16 - z1, y0, x0, 16 - z0, y1, x1);
            case WEST -> box(z0, y0, 16 - x1, z1, y1, 16 - x0);
            default -> Shapes.empty();
        };
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        return click(state, level, pos, player, InteractionHand.MAIN_HAND, hit)
                ? InteractionResult.sidedSuccess(level.isClientSide) : InteractionResult.PASS;
    }

    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                        Player player, InteractionHand hand, BlockHitResult hit) {
        return click(state, level, pos, player, hand, hit)
                ? ItemInteractionResult.sidedSuccess(level.isClientSide) : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private boolean click(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof Rack rack)) return false;
        var facing = state.getValue(HORIZONTAL_FACING);
        var relative = hit.getLocation().subtract(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5)
                .yRot(-(float) Math.toRadians(180 - facing.toYRot()));
        int column = Mth.clamp((int) ((0.5 - relative.x) * 3), 0, 2);
        int row = bottles ? 0 : Mth.clamp((int) ((0.5 - relative.y) * 2), 0, 1);
        return rack.click(player, hand, row * 3 + column);
    }

    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moved) {
        if (!level.isClientSide && !state.is(replacement.getBlock()) && level.getBlockEntity(pos) instanceof Rack rack) {
            Containers.dropContents(level, pos, rack.items);
        }
        super.onRemove(state, level, pos, replacement, moved);
    }

    public static final class Rack extends BlockEntity {
        private final SimpleContainer items;
        private final boolean bottles;
        Rack(BlockPos pos, BlockState state, boolean bottles) {
            super(bottles ? SAUCE_ENTITY : INGREDIENT_ENTITY, pos, state);
            this.bottles = bottles;
            items = new SimpleContainer(bottles ? 3 : 6);
        }
        public ItemStack item(int slot) { return items.getItem(slot); }
        public boolean bottles() { return bottles; }
        public boolean half(int slot) { return slot < 3 || getBlockState().getValue(SUPPORT) == Support.STACKED; }

        private boolean click(Player player, InteractionHand hand, int slot) {
            if (level == null) return false;
            var held = player.getItemInHand(hand);
            var stored = item(slot);
            if (held.isEmpty()) {
                if (stored.isEmpty() || hand == InteractionHand.OFF_HAND) return false;
                if (!level.isClientSide) {
                    int count = !bottles && player.isShiftKeyDown() ? Math.min(stored.getCount(), stored.getMaxStackSize()) : 1;
                    var removed = stored.split(count);
                    if (!bottles) giveBackpackFirst(player, removed);
                    else player.getInventory().placeItemBackInInventory(removed);
                    sync();
                }
                return true;
            }
            if (CondimentFlasks.isFlask(held) != bottles || !stored.isEmpty()
                    && (bottles || !ItemStack.isSameItemSameComponents(stored, held))) return false;
            int limit = bottles ? 1 : half(slot) ? 32 : 64;
            int count = Math.min(held.getCount(), Math.min(limit, held.getMaxStackSize()) - stored.getCount());
            if (count <= 0) return false;
            if (!level.isClientSide) {
                if (stored.isEmpty()) items.setItem(slot, held.split(count));
                else stored.grow(held.split(count).getCount());
                sync();
            }
            return true;
        }

        private void sync() {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            level.playSound(null, worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 1, 1);
        }

        private static void giveBackpackFirst(Player player, ItemStack stack) {
            var inventory = player.getInventory();
            for (int i = 9; i < 36 && !stack.isEmpty(); i++) {
                var stored = inventory.getItem(i);
                if (ItemStack.isSameItemSameComponents(stored, stack)) stored.grow(stack.split(stored.getMaxStackSize() - stored.getCount()).getCount());
            }
            for (int i = 9; i < 36 && !stack.isEmpty(); i++) {
                if (inventory.getItem(i).isEmpty()) inventory.setItem(i, stack.copyAndClear());
            }
            if (!stack.isEmpty()) inventory.placeItemBackInInventory(stack);
        }

        @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            ContainerHelper.saveAllItems(tag, items.getItems(), registries);
        }
        @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            for (int i = 0; i < items.getContainerSize(); i++) items.removeItemNoUpdate(i);
            ContainerHelper.loadAllItems(tag, items.getItems(), registries);
        }
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveWithoutMetadata(registries); }
        @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    }
}
