package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

final class CondimentFlaskBlock extends HorizontalDirectionalBlock {
    private static final MapCodec<CondimentFlaskBlock> CODEC = simpleCodec(CondimentFlaskBlock::new);
    private static final IntegerProperty COUNT = IntegerProperty.create("count", 1, 4);
    private static final VoxelShape SINGLE = box(6, 0, 6, 10, 14, 10);
    private static final VoxelShape DOUBLE_Z = box(3, 0, 5, 13, 14, 11);
    private static final VoxelShape DOUBLE_X = box(5, 0, 3, 11, 14, 13);
    private static final VoxelShape GROUP = box(3, 0, 3, 13, 14, 13);

    CondimentFlaskBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(COUNT, 1).setValue(FACING, Direction.NORTH));
    }

    @Override protected MapCodec<CondimentFlaskBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(COUNT, FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(COUNT)) {
            case 1 -> SINGLE;
            case 2 -> state.getValue(FACING).getAxis() == Direction.Axis.Z ? DOUBLE_Z : DOUBLE_X;
            default -> GROUP;
        };
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                               InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(asItem()) || !ItemStack.isSameItemSameComponents(stack, asItem().getDefaultInstance())
                || state.getValue(COUNT) == 4) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) {
            level.setBlockAndUpdate(pos, state.setValue(COUNT, state.getValue(COUNT) + 1));
            if (!player.isCreative()) stack.shrink(1);
            level.playSound(null, pos, SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 1, 1);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    void takeOne(BlockState state, Level level, BlockPos pos, Player player) {
        player.getCooldowns().addCooldown(asItem(), 4);
        int count = state.getValue(COUNT);
        if (count == 1) level.removeBlock(pos, false);
        else level.setBlockAndUpdate(pos, state.setValue(COUNT, count - 1));
        if (!player.isCreative()) player.getInventory().placeItemBackInInventory(asItem().getDefaultInstance());
        level.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1, 1);
    }
}

