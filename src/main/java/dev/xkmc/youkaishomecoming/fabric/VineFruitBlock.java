package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.core.BlockPos;

import java.util.function.Consumer;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
import vectorwing.farmersdelight.common.registry.ModSounds;

import java.util.List;

abstract class VineFruitBlock extends Block {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public VineFruitBlock(Properties prop) {
        super(prop);
    }

    protected abstract ItemLike getFruit(BlockState state);

    protected abstract BranchCropVineBlock getHanger();

    protected abstract IntegerProperty getAgeProperty();

    protected abstract int getMaxAge();

    protected abstract int getBaseAge();

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(getAgeProperty(), FACING);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return getFruit(state).asItem().getDefaultInstance();
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(getAgeProperty()) == getMaxAge()) {
            if (!level.isClientSide()) {
                var up = pos.above();
                var branch = level.getBlockState(up);
                if (branch.is(getHanger()) && branch.getValue(getHanger().getAgeProperty()) == getHanger().getMaxAge()) {
                    getHanger().pickup(branch, level, up, player);
                } else {
                    pickup(state, level, pos, player);
                }
            }
            level.playSound(player, pos, net.minecraft.sounds.SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F + level.random.nextFloat() * 0.4F);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    protected void pickup(BlockState state, Level level, BlockPos pos, Player player) {
        harvest(state, level, pos, stack -> popResource(level, pos, stack));
        if (player instanceof ServerPlayer sp) {
            GrapeGarden.HARVEST.award(sp);
        }
    }


    void harvest(BlockState state, Level level, BlockPos pos, Consumer<ItemStack> collect) {
        collect.accept(new ItemStack(getFruit(state), 1 + level.random.nextInt(2)));
        level.setBlock(pos, state.setValue(getAgeProperty(), getBaseAge()), 2);
    }
    public BlockState updateShape(BlockState state, Direction dir, BlockState fstate, LevelAccessor level, BlockPos pos, BlockPos fpos) {
        return !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() :
                super.updateShape(state, dir, fstate, level, pos, fpos);
    }

    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos up = pos.above();
        return level.getBlockState(up).is(getHanger());
    }

    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getFluidState().isEmpty();
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return type == PathComputationType.AIR && !this.hasCollision || super.isPathfindable(state, type);
    }

}
