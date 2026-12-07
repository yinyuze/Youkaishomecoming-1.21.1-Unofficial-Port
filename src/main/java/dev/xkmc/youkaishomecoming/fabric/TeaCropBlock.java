package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.core.BlockPos;

import java.util.function.Consumer;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import static net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER;
import static net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER;

final class TeaCropBlock extends CropBlock {
    private static final IntegerProperty AGE = IntegerProperty.create("age", 0, 8);
    private static final TagKey<Block> SOIL = TagKey.create(Registries.BLOCK, YoukaisHomecoming.id("farmland_tea"));
    private static final int TALL_AGE = 6;
    private static final VoxelShape[] YOUNG_SHAPES = {box(0, 0, 0, 16, 5, 16), box(0, 0, 0, 16, 7, 16),
            box(0, 0, 0, 16, 11, 16), box(0, 0, 0, 16, 14, 16)};
    private static final VoxelShape SMALL = box(3, 0, 3, 13, 11, 13);
    private static final VoxelShape BUSH_TOP = box(0, 0, 0, 16, 14, 16);

    TeaCropBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AGE, 0).setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, LOWER));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE, BlockStateProperties.DOUBLE_BLOCK_HALF);
    }

    private static DoubleBlockHalf half(BlockState state) {
        return state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF);
    }

    @Override
    protected IntegerProperty getAgeProperty() {
        return AGE;
    }

    @Override
    public int getMaxAge() {
        return 8;
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return TeaGarden.SEEDS;
    }

    @Override
    protected boolean mayPlaceOn(BlockState ground, BlockGetter level, BlockPos pos) {
        return ground.is(SOIL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int age = getAge(state);
        if (age < YOUNG_SHAPES.length) return YOUNG_SHAPES[age];
        if (age == 4) return SMALL;
        if (half(state) == UPPER) return BUSH_TOP;
        return Shapes.block();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (half(state) == UPPER || getAge(state) < 4) return Shapes.empty();
        return getAge(state) == 4 ? SMALL : Shapes.block();
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return half(state) == LOWER && !isMaxAge(state);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.hasChunksAt(pos.offset(-1, -1, -1), pos.offset(1, 1, 1)) || level.getRawBrightness(pos, 0) < 9) return;
        float speed = getGrowthSpeed(this, level, pos);
        if (getAge(state) >= TALL_AGE) speed /= 4;
        if (random.nextInt((int) (25.0F / speed) + 1) == 0) {
            setGrowth(level, pos, getAge(state) + 1);
        }
    }

    @Override
    public void growCrops(Level level, BlockPos pos, BlockState state) {
        BlockPos root = half(state) == UPPER ? pos.below() : pos;
        BlockState lower = level.getBlockState(root);
        if (lower.is(this) && half(lower) == LOWER) {
            setGrowth(level, root, Math.min(getMaxAge(), getAge(lower) + getBonemealAgeIncrease(level)));
        }
    }

    private void setGrowth(Level level, BlockPos pos, int age) {
        BlockPos top = pos.above();
        BlockState above = level.getBlockState(top);
        if (age >= TALL_AGE && (level.isOutsideBuildHeight(top) || !above.canBeReplaced() && !above.is(this))) {
            age = TALL_AGE - 1;
        }
        var lower = getStateForAge(age);
        level.setBlock(pos, lower, UPDATE_CLIENTS);
        if (age >= TALL_AGE) {
            level.setBlock(top, lower.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, UPPER), UPDATE_CLIENTS);
        } else if (above.is(this) && half(above) == UPPER) {
            level.removeBlock(top, false);
        }
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (half(state) == LOWER) return super.canSurvive(state, level, pos);
        var below = level.getBlockState(pos.below());
        return below.is(this) && half(below) == LOWER && getAge(below) >= TALL_AGE;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
                                    BlockPos pos, BlockPos neighborPos) {
        if (half(state) == LOWER && direction == Direction.UP && getAge(state) >= TALL_AGE
                && (!neighbor.is(this) || half(neighbor) != UPPER)) return Blocks.AIR.defaultBlockState();
        return super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && half(state) == UPPER) {
            BlockPos root = pos.below();
            BlockState lower = level.getBlockState(root);
            if (lower.is(this) && half(lower) == LOWER) {
                if (!player.isCreative()) dropResources(lower, level, root, null, player, player.getMainHandItem());
                level.setBlock(root, Blocks.AIR.defaultBlockState(), UPDATE_CLIENTS | UPDATE_SUPPRESS_DROPS | UPDATE_KNOWN_SHAPE);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockPos root = half(state) == UPPER ? pos.below() : pos;
        BlockState lower = level.getBlockState(root);
        if (!lower.is(this) || getAge(lower) < TALL_AGE) return InteractionResult.PASS;
        if (!level.isClientSide) {
            harvest(level, root, stack -> popResource(level, root, stack));
            level.playSound(null, root, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS,
                    1, 0.8F + level.random.nextFloat() * 0.4F);
            level.gameEvent(GameEvent.BLOCK_CHANGE, root, GameEvent.Context.of(player, level.getBlockState(root)));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    void harvest(Level level, BlockPos root, Consumer<ItemStack> collect) {
        var lower = level.getBlockState(root);
        if (!lower.is(this) || half(lower) != LOWER || getAge(lower) < TALL_AGE) return;
        var contents = switch (getAge(lower)) {
            case 8 -> TeaGarden.SEEDS.getDefaultInstance();
            case 7 -> TeaGarden.CAMELLIA.getDefaultInstance();
            default -> new ItemStack(TeaGarden.LEAVES, 1 + level.random.nextInt(2));
        };
        collect.accept(contents);
        setGrowth(level, root, 4);
    }
}
