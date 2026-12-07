package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

abstract class SteamerBlock extends BaseEntityBlock {
    static final IntegerProperty POT_RACKS = IntegerProperty.create("pot_racks", 0, 2);
    static final IntegerProperty RACKS = IntegerProperty.create("racks", 1, 4);
    static final BooleanProperty CAPPED = BooleanProperty.create("capped");
    static final BooleanProperty WATER = BooleanProperty.create("water");
    private static final VoxelShape[] UNCAPPED = new VoxelShape[4];
    private static final VoxelShape[] COVERED = new VoxelShape[4];

    static {
        for (int i = 0; i < 4; i++) {
            UNCAPPED[i] = box(2, 0, 2, 14, 4 * i + 4, 14);
            COVERED[i] = box(2, 0, 2, 14, 4 * i + 1, 14);
        }
    }

    SteamerBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING, Direction.NORTH).setValue(CAPPED, false));
    }

    static int racks(BlockState state) {
        if (state.hasProperty(POT_RACKS)) return state.getValue(POT_RACKS);
        return state.hasProperty(RACKS) ? state.getValue(RACKS) : 0;
    }

    static int height(BlockState state) {
        return racks(state) + (state.hasProperty(POT_RACKS) ? 2 : 0);
    }

    static boolean capped(Level level, BlockPos pos, BlockState state) {
        return height(state) == 4 ? level.getBlockState(pos.above()).is(Steamer.LID) : state.getValue(CAPPED);
    }

    static int clickedRack(BlockHitResult hit, BlockState state) {
        double y = hit.getLocation().y - hit.getBlockPos().getY();
        int height = y >= 1 || y == 0 && hit.getDirection() == Direction.UP
                ? 3 : Math.clamp((int) ((y - 0.001) * 4), 0, 3);
        return height - (state.hasProperty(POT_RACKS) ? 2 : 0);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HORIZONTAL_FACING, CAPPED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(HORIZONTAL_FACING, rotation.rotate(state.getValue(HORIZONTAL_FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(HORIZONTAL_FACING)));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int height = height(state);
        return state.getValue(CAPPED) ? COVERED[Math.min(3, height)] : UNCAPPED[height - 1];
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SteamerEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, Steamer.ENTITY, SteamerEntity::tick);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof SteamerEntity steamer) steamer.dropRacks(0);
        super.onRemove(state, level, pos, next, moved);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.hasProperty(WATER) && !state.getValue(WATER) && stack.is(Items.WATER_BUCKET)) {
            if (!level.isClientSide) {
                level.setBlockAndUpdate(pos, state.setValue(WATER, true));
                if (!player.isCreative()) player.setItemInHand(hand, Items.BUCKET.getDefaultInstance());
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1, 1);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        boolean placed = stack.is(Steamer.LID.asItem()) && addLid(level, pos, state)
                || stack.is(Steamer.RACK.asItem()) && !player.isShiftKeyDown() && addRack(level, pos, state);
        if (placed) {
            if (!level.isClientSide && !player.isCreative()) stack.shrink(1);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!player.isShiftKeyDown() && level.getBlockEntity(pos) instanceof SteamerEntity steamer
                && steamer.insertByHand(clickedRack(hit, state), preferredSlot(level, pos, state, hit), player, stack)) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        int height = height(state);
        double hitY = hit.getLocation().y - pos.getY();
        if (state.getValue(CAPPED) && (hit.getDirection() == Direction.UP || hitY >= height / 4.0)) {
            if (!level.isClientSide) {
                level.setBlockAndUpdate(pos, state.setValue(CAPPED, false));
                giveLid(player);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!(level.getBlockEntity(pos) instanceof SteamerEntity steamer)) return InteractionResult.PASS;
        int layer = clickedRack(hit, state);
        if (steamer.takeByHand(layer, preferredSlot(level, pos, state, hit), player)) {
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (player.isShiftKeyDown() && racks(state) > 0
                && (layer == racks(state) - 1 || hit.getDirection() == Direction.UP) && removeRack(level, pos, state, steamer)) {
            if (!level.isClientSide) player.getInventory().placeItemBackInInventory(Steamer.RACK.asItem().getDefaultInstance());
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    private static int preferredSlot(Level level, BlockPos pos, BlockState state, BlockHitResult hit) {
        if (hit.getDirection() != Direction.UP || capped(level, pos, state)) return -1;
        boolean east = hit.getLocation().x - pos.getX() > 0.5;
        boolean south = hit.getLocation().z - pos.getZ() > 0.5;
        return east ? south ? 2 : 1 : south ? 3 : 0;
    }

    private static boolean addLid(Level level, BlockPos pos, BlockState state) {
        if (capped(level, pos, state)) return false;
        if (height(state) < 4) {
            if (!level.isClientSide) level.setBlockAndUpdate(pos, state.setValue(CAPPED, true));
            return true;
        }
        return placeAbove(level, pos.above(), oriented(Steamer.LID, state));
    }

    private static boolean addRack(Level level, BlockPos pos, BlockState state) {
        IntegerProperty property = state.hasProperty(POT_RACKS) ? POT_RACKS : RACKS;
        if (height(state) < 4) {
            boolean moveLid = height(state) == 3 && state.getValue(CAPPED);
            if (moveLid && !placeAbove(level, pos.above(), oriented(Steamer.LID, state))) return false;
            if (!level.isClientSide) {
                var next = state.setValue(property, racks(state) + 1);
                level.setBlockAndUpdate(pos, moveLid ? next.setValue(CAPPED, false) : next);
            }
            return true;
        }
        BlockPos top = pos.above();
        while (!level.isOutsideBuildHeight(top) && level.getBlockState(top).is(Steamer.RACK)) {
            var upper = level.getBlockState(top);
            if (height(upper) < 4) return addRack(level, top, upper);
            top = top.above();
        }
        if (level.isOutsideBuildHeight(top)) return false;
        if (level.getBlockState(top).is(Steamer.LID)) {
            if (!level.isClientSide) level.setBlockAndUpdate(top, oriented(Steamer.RACK, state).setValue(CAPPED, true));
            return true;
        }
        return placeAbove(level, top, oriented(Steamer.RACK, state));
    }

    private static boolean removeRack(Level level, BlockPos pos, BlockState state, SteamerEntity steamer) {
        var above = level.getBlockState(pos.above());
        if (height(state) == 4 && above.is(Steamer.RACK)) return false;
        if (level.isClientSide) return true;
        steamer.dropRacks(racks(state) - 1);
        boolean moveLid = height(state) == 4 && above.is(Steamer.LID);
        if (moveLid) level.removeBlock(pos.above(), false);
        if (state.is(Steamer.RACK) && racks(state) == 1) {
            if (state.getValue(CAPPED)) level.setBlockAndUpdate(pos, oriented(Steamer.LID, state));
            else level.removeBlock(pos, false);
        } else {
            var property = state.hasProperty(POT_RACKS) ? POT_RACKS : RACKS;
            level.setBlockAndUpdate(pos, state.setValue(property, racks(state) - 1)
                    .setValue(CAPPED, moveLid || state.getValue(CAPPED)));
        }
        return true;
    }

    private static BlockState oriented(Block block, BlockState state) {
        return block.defaultBlockState().setValue(HORIZONTAL_FACING, state.getValue(HORIZONTAL_FACING));
    }

    private static boolean placeAbove(Level level, BlockPos pos, BlockState state) {
        if (level.isOutsideBuildHeight(pos) || !level.getBlockState(pos).canBeReplaced()) return false;
        return level.isClientSide || level.setBlockAndUpdate(pos, state);
    }

    private static void giveLid(Player player) {
        var stack = Steamer.LID.asItem().getDefaultInstance();
        if (!player.isShiftKeyDown() && player.getMainHandItem().isEmpty()) player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        else player.getInventory().placeItemBackInInventory(stack);
    }

    static final class Pot extends SteamerBlock {
        private static final MapCodec<Pot> CODEC = simpleCodec(Pot::new);

        Pot(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(POT_RACKS, 0).setValue(WATER, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(POT_RACKS, WATER);
        }

        @Override
        protected MapCodec<Pot> codec() {
            return CODEC;
        }
    }

    static final class Rack extends SteamerBlock {
        private static final MapCodec<Rack> CODEC = simpleCodec(Rack::new);

        Rack(Properties properties) {
            super(properties);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(RACKS);
        }

        @Override
        protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
                                         BlockPos pos, BlockPos neighborPos) {
            if (direction == Direction.DOWN && !(neighbor.getBlock() instanceof SteamerBlock && height(neighbor) == 4)
                    && !neighbor.isCollisionShapeFullBlock(level, neighborPos) && !Block.canSupportCenter(level, neighborPos, Direction.UP)) {
                return Blocks.AIR.defaultBlockState();
            }
            return super.updateShape(state, direction, neighbor, level, pos, neighborPos);
        }

        @Override
        protected MapCodec<Rack> codec() {
            return CODEC;
        }
    }

    static final class Lid extends Block {
        private static final MapCodec<Lid> CODEC = simpleCodec(Lid::new);

        Lid(Properties properties) {
            super(properties);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(HORIZONTAL_FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
        }

        @Override
        protected BlockState rotate(BlockState state, Rotation rotation) {
            return state.setValue(HORIZONTAL_FACING, rotation.rotate(state.getValue(HORIZONTAL_FACING)));
        }

        @Override
        protected BlockState mirror(BlockState state, Mirror mirror) {
            return state.rotate(mirror.getRotation(state.getValue(HORIZONTAL_FACING)));
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return COVERED[0];
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide) {
                level.removeBlock(pos, false);
                giveLid(player);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        protected MapCodec<Lid> codec() {
            return CODEC;
        }
    }
}
