package dev.xkmc.youkaishomecoming.fabric;

import dev.xkmc.youkaishomecoming.fabric.RopeLoggedCropBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;
import java.util.ArrayList;
import java.util.List;

abstract class DoubleRopeCropBlock extends RopeLoggedCropBlock {

    public static final BooleanProperty ROOT = BooleanProperty.create("rooted");

    public DoubleRopeCropBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(ROOT, true));
    }

    @Override
    protected boolean mayGrow(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        return state.getValue(ROOT) &&
                super.mayGrow(state, level, pos, random) &&
                mayGrowTo(state, level, pos, state.getValue(getAgeProperty()) + 1);
    }

    @Override
    protected boolean mayGrowTo(BlockState state, LevelReader level, BlockPos pos, int age) {
        if (age >= getDoubleBlockStart()) {
            BlockState upper = level.getBlockState(pos.above());
            if (!upper.isAir() && !upper.is(this) && !isRope(upper))
                return false;
        }
        return super.mayGrowTo(state, level, pos, age);
    }

    @Override
    protected void growTo(BlockState state, ServerLevel level, BlockPos pos, int age) {
        super.growTo(state, level, pos, age);
        if (age >= getDoubleBlockStart()) {
            var upper = level.getBlockState(pos.above());
            boolean ropped = isRope(upper) || upper.is(this) && upper.getValue(ROPELOGGED);
            var next = state
                    .setValue(getAgeProperty(), age)
                    .setValue(ROOT, false)
                    .setValue(ROPELOGGED, ropped);
            level.setBlock(pos.above(), next, 2);
        }
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        if (!mayGrowTo(state, level, pos, state.getValue(getAgeProperty()) + 1))
            return false;
        return super.isValidBonemealTarget(level, pos, state);
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        if (!state.getValue(ROOT)) {
            var lower = level.getBlockState(pos.below());
            if (!lower.is(this)) return;
            performBonemeal(level, random, pos.below(), lower);
            return;
        }
        super.performBonemeal(level, random, pos, state);
    }

    @Override
    protected void pickup(BlockState state, Level level, BlockPos pos, Player player) {
        harvest(state, level, pos, stack -> popResource(level, pos, stack));
    }

    void harvest(BlockState state, Level level, BlockPos pos, Consumer<ItemStack> collect) {
        if (!state.getValue(ROOT)) {
            var lower = level.getBlockState(pos.below());
            if (lower.is(this) && lower.getValue(ROOT)) harvest(lower, level, pos.below(), collect);
            return;
        }
        collect.accept(new ItemStack(getFruit(), 1 + level.random.nextInt(2)));
        level.setBlock(pos, state.setValue(getAgeProperty(), getBaseAge()), 2);
        var up = level.getBlockState(pos.above());
        if (up.is(this)) {
            level.setBlock(pos.above(), up.setValue(getAgeProperty(), getBaseAge()), 2);
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ROOT);
    }

    public abstract int getDoubleBlockStart();

    public boolean canSurvive(BlockState pState, LevelReader pLevel, BlockPos pPos) {
        if (pState.getValue(ROOT)) {
            return super.canSurvive(pState, pLevel, pPos);
        }
        var lower = pLevel.getBlockState(pPos.below());
        return lower.is(this) && lower.getValue(ROOT);
    }

    public BlockState updateShape(BlockState state, Direction dir, BlockState sourceState, LevelAccessor level, BlockPos pos, BlockPos sourcePos) {
        boolean root = state.getValue(ROOT);
        if (root && dir == Direction.DOWN && !state.canSurvive(level, pos)) {
            level.scheduleTick(pos, this, 1);
            return state;
        }
        if (dir.getAxis() == Direction.Axis.Y) {
            boolean illegal = !sourceState.is(this) || sourceState.getValue(ROOT) == root;
            if (!root && dir == Direction.DOWN && illegal) {
                level.scheduleTick(pos, this, 1);
                return state;
            }
            if (root && dir == Direction.UP && illegal) {
                if (state.getValue(getAgeProperty()) >= getDoubleBlockStart()) {
                    level.scheduleTick(pos, this, 1);
                    return state;
                }
            }
        }
        return super.updateShape(state, dir, sourceState, level, pos, sourcePos);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(ROOT) && state.getValue(getAgeProperty()) >= getDoubleBlockStart()
                && !level.getBlockState(pos.above()).is(this) && state.canSurvive(level, pos)) {
            level.setBlock(pos, state.setValue(getAgeProperty(), getDoubleBlockStart() - 1), Block.UPDATE_CLIENTS);
            return;
        }
        super.tick(state, level, pos, random);
    }
}
