package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED;

public final class MokaBlock extends BaseEntityBlock implements SimpleWaterloggedBlock {
    private static final MapCodec<MokaBlock> CODEC = simpleCodec(MokaBlock::new);
    private static final VoxelShape POT = box(5.5, 0, 5.5, 10.5, 8.5, 10.5);
    private static final VoxelShape TRAY = Shapes.or(POT, box(0, -1, 0, 16, 0, 16));
    private static final EnumProperty<Support> SUPPORT = EnumProperty.create("support", Support.class);
    private static final ResourceLocation BOIL = ResourceLocation.parse("farmersdelight:block.cooking_pot.boil");
    private static final ResourceLocation BOIL_SOUP = ResourceLocation.parse("farmersdelight:block.cooking_pot.boil_soup");

    MokaBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING, Direction.NORTH)
                .setValue(WATERLOGGED, false).setValue(SUPPORT, Support.NONE));
    }

    @Override
    protected MapCodec<MokaBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HORIZONTAL_FACING, WATERLOGGED, SUPPORT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        var pos = context.getClickedPos();
        var level = context.getLevel();
        return defaultBlockState().setValue(HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite())
                .setValue(WATERLOGGED, level.getFluidState(pos).getType() == Fluids.WATER)
                .setValue(SUPPORT, context.getClickedFace() == Direction.DOWN ? Support.HANDLE : baseSupport(level, pos));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return direction.getAxis().isVertical() && state.getValue(SUPPORT) != Support.HANDLE
                ? state.setValue(SUPPORT, baseSupport(level, pos)) : state;
    }

    private static Support baseSupport(LevelAccessor level, BlockPos pos) {
        return KitchenHeat.needsTray(level, pos) ? Support.TRAY : Support.NONE;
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
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return POT;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(SUPPORT) == Support.TRAY ? TRAY : POT;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.isEmpty() && level.getBlockEntity(pos) instanceof MokaEntity pot && pot.canServe(stack)) {
            if (!level.isClientSide) {
                var coffee = pot.serve(stack);
                player.getInventory().placeItemBackInInventory(coffee);
                level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundSource.BLOCKS, 1, 1);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isShiftKeyDown() && player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty()) {
            if (!level.isClientSide) {
                var support = state.getValue(SUPPORT) == Support.HANDLE ? baseSupport(level, pos) : Support.HANDLE;
                level.setBlockAndUpdate(pos, state.setValue(SUPPORT, support));
                level.playSound(null, pos, SoundEvents.LANTERN_PLACE, SoundSource.BLOCKS, 0.7F, 1);
            }
        } else if (!level.isClientSide && level.getBlockEntity(pos) instanceof MokaEntity pot) {
            player.openMenu(pot);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        var stack = super.getCloneItemStack(level, pos, state);
        if (level.getBlockEntity(pos) instanceof MokaEntity pot) stack.applyComponents(pot.collectComponents());
        return stack;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof MokaEntity pot
                ? net.minecraft.world.inventory.AbstractContainerMenu.getRedstoneSignalFromContainer(pot.inventory()) : 0;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof MokaEntity pot) {
            pot.dropLooseItems();
            level.updateNeighbourForOutputSignal(pos, this);
        }
        super.onRemove(state, level, pos, next, moved);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MokaEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, MokaPot.ENTITY, level.isClientSide ? MokaEntity::animate : MokaEntity::tick);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!(level.getBlockEntity(pos) instanceof MokaEntity pot) || !pot.isHeated() || random.nextInt(10) != 0) return;
        var sound = BuiltInRegistries.SOUND_EVENT.get(pot.meal().isEmpty() ? BOIL : BOIL_SOUP);
        if (sound == null) sound = SoundEvents.BUBBLE_COLUMN_BUBBLE_POP;
        level.playLocalSound(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, sound,
                SoundSource.BLOCKS, 0.5F, random.nextFloat() * 0.2F + 0.9F, false);
    }

    private enum Support implements StringRepresentable {
        NONE("none"), HANDLE("handle"), TRAY("tray");

        private final String name;

        Support(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
