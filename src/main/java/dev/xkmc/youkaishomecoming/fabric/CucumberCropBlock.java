package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import vectorwing.farmersdelight.common.registry.ModBlocks;
import vectorwing.farmersdelight.common.tag.ModTags;

final class CucumberCropBlock extends CropBlock {
    private static final MapCodec<CucumberCropBlock> CODEC = simpleCodec(CucumberCropBlock::new);
    static final BooleanProperty ROOTED = BooleanProperty.create("rooted");
    static final BooleanProperty ROPELOGGED = BooleanProperty.create("ropelogged");
    private static final int REGROW_AGE = 4;
    private static final VoxelShape ROPE = box(7, 0, 7, 9, 16, 9);
    private static final VoxelShape FULL = box(0, 0, 2, 12, 16, 14);
    private static final VoxelShape[] ROOT = {box(0, 0, 2, 12, 7, 14), box(0, 0, 2, 12, 10, 14), box(0, 0, 2, 12, 13, 14)};
    private static final VoxelShape[] VINE = {box(0, 0, 2, 12, 9, 14), box(0, 0, 2, 12, 10, 14), box(0, 0, 2, 12, 15, 14)};
    private static final VoxelShape[] ROPED_ROOT = withRope(ROOT);
    private static final VoxelShape[] ROPED_VINE = withRope(VINE);

    CucumberCropBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(ROOTED, true).setValue(ROPELOGGED, false));
    }

    @Override public MapCodec<? extends CropBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ROOTED, ROPELOGGED);
    }

    @Override protected ItemLike getBaseSeedId() { return CucumberGarden.SEEDS; }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int age = getAge(state);
        if (age >= ROOT.length) return FULL;
        if (state.getValue(ROOTED)) return (state.getValue(ROPELOGGED) ? ROPED_ROOT : ROOT)[age];
        return (state.getValue(ROPELOGGED) ? ROPED_VINE : VINE)[age];
    }

    private static VoxelShape[] withRope(VoxelShape[] shapes) {
        return new VoxelShape[]{Shapes.or(shapes[0], ROPE), Shapes.or(shapes[1], ROPE), Shapes.or(shapes[2], ROPE)};
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return state.getValue(ROOTED) ? super.canSurvive(state, level, pos)
                : level.getBlockState(pos.below()).is(this) && (level.getRawBrightness(pos, 0) >= 8 || level.canSeeSky(pos));
    }

    @Override protected boolean isRandomlyTicking(BlockState state) { return true; }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.hasChunksAt(pos.offset(-1, -1, -1), pos.offset(1, 1, 1)) || level.getRawBrightness(pos, 0) < 9) return;
        int age = getAge(state);
        if (age < getMaxAge() && random.nextInt((int) (25F / getGrowthSpeed(this, level, pos)) + 1) == 0) {
            state = state.setValue(AGE, age + 1);
            level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        }
        climb(state, level, pos, random);
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        int age = Math.min(getMaxAge(), getAge(state) + getBonemealAgeIncrease(level) / 2);
        var grown = state.setValue(AGE, age);
        level.setBlock(pos, grown, Block.UPDATE_CLIENTS);
        climb(grown, level, pos, random);
    }

    private void climb(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (getAge(state) < REGROW_AGE || !state.getValue(ROPELOGGED) || random.nextFloat() > 0.3F
                || !isRope(level.getBlockState(pos.above()))) return;
        var below = level.getBlockState(pos.below());
        if (state.getValue(ROOTED) || below.is(this) && below.getValue(ROOTED)) {
            level.setBlockAndUpdate(pos.above(), defaultBlockState().setValue(ROOTED, false).setValue(ROPELOGGED, true));
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof BlockItem item && isRope(item.getBlock().defaultBlockState())) {
            if (state.getValue(ROPELOGGED)) return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
            if (!level.isClientSide) {
                level.setBlock(pos, state.setValue(ROPELOGGED, true), Block.UPDATE_CLIENTS);
                if (!player.isCreative()) stack.shrink(1);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!isMaxAge(state)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        harvest(state, level, pos, player);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!isMaxAge(state)) return InteractionResult.PASS;
        harvest(state, level, pos, player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private void harvest(BlockState state, Level level, BlockPos pos, Player player) {
        if (level.isClientSide) return;
        popResource(level, pos, new ItemStack(CucumberGarden.FRUIT, 1 + level.random.nextInt(2)));
        level.playSound(null, pos, state.getSoundType().getBreakSound(), SoundSource.BLOCKS, 1, 0.8F + level.random.nextFloat() * 0.4F);
        level.setBlock(pos, state.setValue(AGE, REGROW_AGE), Block.UPDATE_CLIENTS);
        if (player instanceof ServerPlayer server && level.getBlockState(pos.below()).is(this)
                && level.getBlockState(pos.below(2)).is(this)) CucumberGarden.TOP_HARVEST.award(server);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        if (!state.canSurvive(level, pos)) level.scheduleTick(pos, this, 1);
        return state;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.canSurvive(level, pos)) return;
        if (level.destroyBlock(pos, true)) restoreRope(state, level, pos);
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
                              @Nullable BlockEntity entity, ItemStack tool) {
        super.playerDestroy(level, player, pos, state, entity, tool);
        restoreRope(state, level, pos);
    }

    private static void restoreRope(BlockState state, Level level, BlockPos pos) {
        if (state.getValue(ROPELOGGED) && level.isEmptyBlock(pos)) level.setBlockAndUpdate(pos, ModBlocks.ROPE.get().defaultBlockState());
    }

    private static boolean isRope(BlockState state) {
        return state.is(ModTags.ROPES) || state.is(ModBlocks.ROPE.get());
    }
}

