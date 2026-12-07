package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

final class KettleBlock extends BaseEntityBlock {
    private static final MapCodec<KettleBlock> CODEC = simpleCodec(KettleBlock::new);
    private static final EnumProperty<Support> SUPPORT = EnumProperty.create("support", Support.class);
    private static final VoxelShape SHAPE = box(3, 0, 3, 13, 7, 13);
    private static final VoxelShape TRAY = Shapes.or(SHAPE, box(0, -1, 0, 16, 0, 16));
    private static final ResourceLocation BOIL = ResourceLocation.parse("farmersdelight:block.cooking_pot.boil");

    KettleBlock(Properties settings) {
        super(settings);
        registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING, Direction.NORTH).setValue(SUPPORT, Support.NONE));
    }

    @Override
    protected MapCodec<KettleBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HORIZONTAL_FACING, SUPPORT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite())
                .setValue(SUPPORT, context.getClickedFace() == Direction.DOWN ? Support.HANDLE : baseSupport(context.getLevel(), context.getClickedPos()));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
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
    protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(SUPPORT) == Support.TRAY ? TRAY : SHAPE;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity user, ItemStack stack) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof KettleEntity kettle) kettle.unpack(stack);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack input, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (input.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!(level.getBlockEntity(pos) instanceof KettleEntity kettle)) return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;

        var tank = kettle.tank();
        if (input.is(Items.GLASS_BOTTLE) && tank.getResource().getFluid() instanceof KitchenFluid drink && tank.getAmount() >= KitchenFluid.BOTTLE) {
            try (var transaction = Transaction.openOuter()) {
                if (tank.extract(tank.getResource(), KitchenFluid.BOTTLE, transaction) != KitchenFluid.BOTTLE) return ItemInteractionResult.CONSUME;
                transaction.commit();
            }
            if (!player.isCreative()) input.shrink(1);
            player.getInventory().placeItemBackInInventory(drink.drink().getDefaultInstance());
            level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.7F, 1);
        } else if (isWaterBottle(input)) {
            try (var transaction = Transaction.openOuter()) {
                if (tank.insert(FluidVariant.of(Fluids.WATER), KitchenFluid.BOTTLE, transaction) != KitchenFluid.BOTTLE) {
                    return ItemInteractionResult.CONSUME;
                }
                transaction.commit();
            }
            if (!player.isCreative()) {
                input.shrink(1);
                player.getInventory().placeItemBackInInventory(Items.GLASS_BOTTLE.getDefaultInstance());
            }
            level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.7F, 1);
        } else if (FluidStorageUtil.interactWithFluidStorage(tank, player, hand)) {
            return ItemInteractionResult.CONSUME;
        } else if (!input.is(Items.WATER_BUCKET) && !input.is(Items.BUCKET) && !input.is(Items.GLASS_BOTTLE)
                && kettle.addIngredient(input)) {
            input.shrink(1);
            level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.7F, 1);
        }
        return ItemInteractionResult.CONSUME;
    }

    private static boolean isWaterBottle(ItemStack stack) {
        var potion = stack.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
        return stack.is(Items.POTION) && potion != null && potion.is(net.minecraft.world.item.alchemy.Potions.WATER);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof KettleEntity kettle) {
            if (player.isShiftKeyDown()) kettle.dump();
            else {
                var support = state.getValue(SUPPORT) == Support.HANDLE ? baseSupport(level, pos) : Support.HANDLE;
                level.setBlockAndUpdate(pos, state.setValue(SUPPORT, support));
                level.playSound(null, pos, SoundEvents.LANTERN_PLACE, SoundSource.BLOCKS, 0.7F, 1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof KettleEntity kettle) kettle.dump();
        super.onRemove(state, level, pos, next, moved);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new KettleEntity(pos, state); }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Kettle.ENTITY, (world, pos, current, pot) -> pot.tick());
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!KitchenHeat.isHeated(level, pos)) return;
        if (random.nextInt(10) == 0) {
            var sound = BuiltInRegistries.SOUND_EVENT.get(BOIL);
            if (sound == null) sound = SoundEvents.BUBBLE_COLUMN_BUBBLE_POP;
            level.playLocalSound(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, sound, SoundSource.BLOCKS, 0.5F,
                    0.9F + random.nextFloat() * 0.2F, false);
        }
        if (random.nextFloat() < 0.2F) {
            level.addParticle(ParticleTypes.BUBBLE_POP, pos.getX() + 0.3 + random.nextDouble() * 0.4,
                    pos.getY() + 0.5, pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0, 0);
        }
        if (random.nextFloat() < 0.05F) KitchenHeat.steam(level, pos, 0.5, 0.3);
    }

    private enum Support implements StringRepresentable {
        NONE, HANDLE, TRAY;

        @Override
        public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }
}
