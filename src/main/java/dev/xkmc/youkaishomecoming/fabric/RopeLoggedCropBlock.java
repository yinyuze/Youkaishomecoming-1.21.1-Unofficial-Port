package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import vectorwing.farmersdelight.common.registry.ModBlocks;
import vectorwing.farmersdelight.common.tag.ModTags;

import org.jetbrains.annotations.Nullable;
import java.util.List;

abstract class RopeLoggedCropBlock extends CropBlock {

    public static boolean isRope(BlockState state) {
        // Check if the block is tagged as a rope, fallback to FD's rope block
        return state.is(ModTags.ROPES) || state.is(ModBlocks.ROPE.get());
    }

    public static BlockState getRopeBlock() {
        // Use Farmer's Delight rope block as default
        return ModBlocks.ROPE.get().defaultBlockState();
    }

    public static final BooleanProperty ROPELOGGED = BooleanProperty.create("ropelogged");

    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 16, 14);

    public RopeLoggedCropBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(getAgeProperty(), 0)
                .setValue(ROPELOGGED, false)
        );
    }

    protected abstract ItemLike getBaseSeedId();

    protected abstract ItemLike getFruit();

    public abstract int getBaseAge();

    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.hasChunksAt(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) return;
        if (!mayGrow(state, level, pos, random)) return;
        int age = getAge(state);
        if (mayGrowTo(state, level, pos, age + 1)) {
            float speed = getGrowthSpeed(this, level, pos);
            if (random.nextInt((int) (25.0F / speed) + 1) == 0) {
                growTo(state, level, pos, age + 1);
            }
        }
        postGrowth(level, pos, random);
    }

    protected boolean mayGrowTo(BlockState state, LevelReader level, BlockPos pos, int age) {
        return age <= getMaxAge();
    }

    protected void growTo(BlockState state, ServerLevel level, BlockPos pos, int age) {
        level.setBlock(pos, state.setValue(getAgeProperty(), age), 2);
    }

    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        int newAge = getAge(state) + getBonemealAgeIncrease(level);
        int maxAge = getMaxAge();
        if (newAge > maxAge) {
            newAge = maxAge;
        }
        if (mayGrowTo(state, level, pos, newAge)) {
            growTo(state, level, pos, newAge);
        }
        postGrowth(level, pos, random);
    }

    public void postGrowth(ServerLevel level, BlockPos pos, RandomSource random) {

    }

    protected int getBonemealAgeIncrease(Level level) {
        return super.getBonemealAgeIncrease(level) / 2;
    }

    protected boolean mayGrow(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        return level.getRawBrightness(pos, 0) >= 9;
    }

    protected void pickup(BlockState state, Level level, BlockPos pos, Player player) {
        int quantity = 1 + level.random.nextInt(2);
        popResource(level, pos, new ItemStack(getFruit(), quantity));
        // Use vanilla crop break sound instead of FD's tomato sound (which doesn't exist in 1.21.1)
        level.playSound(null, pos, state.getSoundType().getBreakSound(), SoundSource.BLOCKS, 1.0F, 0.8F + level.random.nextFloat() * 0.4F);
        level.setBlock(pos, state.setValue(getAgeProperty(), getBaseAge()), 2);
    }

    @Override
    public ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        boolean isRope = false;
        if (stack.getItem() instanceof BlockItem item) {
            isRope = isRope(item.getBlock().defaultBlockState());
        }
        if (!isRope) {
            int age = state.getValue(getAgeProperty());
            boolean isMature = age == getMaxAge();
            if (!isMature && player.getItemInHand(hand).is(Items.BONE_MEAL)) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            } else if (isMature) {
                if (!level.isClientSide) pickup(state, level, pos, player);
                return ItemInteractionResult.SUCCESS;
            } else {
                return super.useItemOn(stack, state, level, pos, player, hand, hit);
            }
        }
        if (!state.getValue(ROPELOGGED)) {
            if (!level.isClientSide()) {
                level.setBlock(pos, state.setValue(ROPELOGGED, true), 2);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
            return ItemInteractionResult.SUCCESS;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!isMaxAge(state)) return net.minecraft.world.InteractionResult.PASS;
        if (!level.isClientSide) pickup(state, level, pos, player);
        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }

    public boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(getAgeProperty(), ROPELOGGED);
    }

    public boolean hasGoodCropConditions(LevelReader level, BlockPos pos) {
        return level.getRawBrightness(pos, 0) >= 8 || level.canSeeSky(pos);
    }

    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state, @Nullable BlockEntity be, ItemStack stack) {
        boolean rope = state.getValue(ROPELOGGED);
        super.playerDestroy(level, player, pos, state, be, stack);
        if (rope) {
            destroyAndPlaceRope(level, pos);
        }
    }

    public BlockState updateShape(BlockState state, Direction facing, BlockState fstate, LevelAccessor level, BlockPos cpos, BlockPos fpos) {
        if (!state.canSurvive(level, cpos)) {
            level.scheduleTick(cpos, this, 1);
        }
        return state;
    }

    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.canSurvive(level, pos)) return;
        level.destroyBlock(pos, true);
        if (state.getValue(ROPELOGGED)) {
            destroyAndPlaceRope(level, pos);
        }
    }

    public static void destroyAndPlaceRope(Level level, BlockPos pos) {
        level.setBlockAndUpdate(pos, getRopeBlock());
    }

}
