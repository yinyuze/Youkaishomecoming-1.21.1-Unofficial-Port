package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

public final class WineShelf extends BaseEntityBlock {
    private static final MapCodec<WineShelf> CODEC = simpleCodec(WineShelf::new);
    public static final Block BLOCK = Registry.register(BuiltInRegistries.BLOCK, id("spruce_wine_shelf"),
            new WineShelf(Properties.ofFullCopy(Blocks.SPRUCE_PLANKS).noOcclusion()));
    static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, id("spruce_wine_shelf"), new BlockItem(BLOCK, new Item.Properties()));
    public static final BlockEntityType<ShelfEntity> ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            id("wine_shelf"), BlockEntityType.Builder.of(ShelfEntity::new, BLOCK).build(null));

    private WineShelf(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING, Direction.NORTH));
    }

    @Override protected MapCodec<WineShelf> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new ShelfEntity(pos, state); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> states) { states.add(HORIZONTAL_FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return interact(state, level, pos, player, InteractionHand.MAIN_HAND, hit)
                ? InteractionResult.sidedSuccess(level.isClientSide) : InteractionResult.PASS;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        return interact(state, level, pos, player, hand, hit)
                ? ItemInteractionResult.sidedSuccess(level.isClientSide) : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private boolean interact(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        var dir = state.getValue(HORIZONTAL_FACING);
        if (hit.getDirection() != dir || !(level.getBlockEntity(pos) instanceof ShelfEntity shelf)) return false;
        var vec = hit.getLocation().subtract(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5)
                .yRot(-(float) Math.toRadians(180 - dir.toYRot()));
        int x = Mth.clamp((int) ((0.5 - vec.x) * 3), 0, 2);
        int y = Mth.clamp((int) ((0.5 - vec.y) * 3), 0, 2);
        return shelf.click(player, hand, x + y * 3);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!level.isClientSide && !state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof ShelfEntity shelf) {
            Containers.dropContents(level, pos, shelf.items);
        }
        super.onRemove(state, level, pos, next, moved);
    }

    public static final class ShelfEntity extends BlockEntity {
        private final SimpleContainer items = new SimpleContainer(9);

        ShelfEntity(BlockPos pos, BlockState state) { super(ENTITY, pos, state); }

        public ItemStack item(int index) { return items.getItem(index); }

        private boolean click(Player player, InteractionHand hand, int index) {
            var held = player.getItemInHand(hand);
            var stored = item(index);
            if (stored.isEmpty() && !CondimentFlasks.isFlask(held)) return false;
            if (level != null && !level.isClientSide) {
                if (stored.isEmpty()) items.setItem(index, held.split(1));
                else {
                    items.setItem(index, ItemStack.EMPTY);
                    if (held.isEmpty()) player.setItemInHand(hand, stored);
                    else player.getInventory().placeItemBackInInventory(stored);
                }
                setChanged();
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
            return true;
        }

        @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            ContainerHelper.saveAllItems(tag, items.getItems(), registries);
        }
        @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            for (int index = 0; index < items.getContainerSize(); index++) items.removeItemNoUpdate(index);
            ContainerHelper.loadAllItems(tag, items.getItems(), registries);
        }
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveWithoutMetadata(registries); }
        @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    }
}
