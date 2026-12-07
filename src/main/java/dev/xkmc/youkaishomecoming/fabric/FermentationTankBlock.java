package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN;

final class FermentationTankBlock extends BaseEntityBlock {
    private static final MapCodec<FermentationTankBlock> CODEC = simpleCodec(FermentationTankBlock::new);
    private static final VoxelShape OPEN_SHAPE = box(1, 0, 1, 15, 14, 15);
    private static final VoxelShape CLOSED_SHAPE = box(1, 0, 1, 15, 15, 15);

    FermentationTankBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(OPEN, false));
    }

    @Override protected MapCodec<FermentationTankBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new FermentationTankEntity(pos, state); }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OPEN);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(OPEN) ? OPEN_SHAPE : CLOSED_SHAPE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!state.getValue(OPEN) || stack.isEmpty() || !(level.getBlockEntity(pos) instanceof FermentationTankEntity vessel)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        var tank = vessel.tank();
        if (tank.getResource().getFluid() instanceof KitchenFluid drink && stack.is(drink.container())) {
            try (var transaction = Transaction.openOuter()) {
                if (tank.extract(tank.getResource(), KitchenFluid.BOTTLE, transaction) != KitchenFluid.BOTTLE) return ItemInteractionResult.CONSUME;
                transaction.commit();
            }
            if (!player.isCreative()) stack.shrink(1);
            player.getInventory().placeItemBackInInventory(drink.drink().getDefaultInstance());
            level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.7F, 1);
        } else if (!FluidStorageUtil.interactWithFluidStorage(tank, player, hand)
                && !CondimentFlasks.isFlask(stack)
                && !stack.is(Items.BUCKET) && !stack.is(Items.WATER_BUCKET) && !stack.is(Items.GLASS_BOTTLE)
                && vessel.inventory().addItem(stack.copyWithCount(1)).isEmpty()) {
            stack.shrink(1);
        }
        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof FermentationTankEntity vessel)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            if (state.getValue(OPEN) && player.isShiftKeyDown()) vessel.dump();
            else level.setBlockAndUpdate(pos, state.cycle(OPEN));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof FermentationTankEntity vessel) vessel.dump();
        super.onRemove(state, level, pos, next, moved);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, FermentationTank.ENTITY, (world, pos, current, vessel) -> vessel.tick());
    }
}
