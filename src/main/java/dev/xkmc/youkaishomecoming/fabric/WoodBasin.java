package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class WoodBasin extends BaseEntityBlock {
    private static final PlayerActionTrigger SQUEEZED = PlayerActionTrigger.register("basin");
    private static final MapCodec<WoodBasin> CODEC = simpleCodec(WoodBasin::new);
    private static final VoxelShape SHAPE = Shapes.join(box(0, 0, 0, 16, 8, 16), box(1, 4, 1, 15, 10, 15), BooleanOp.ONLY_FIRST);
    public static final Block BLOCK = Registry.register(BuiltInRegistries.BLOCK, id("wood_basin"),
            new WoodBasin(Properties.ofFullCopy(Blocks.OAK_PLANKS).noOcclusion()));
    static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, id("wood_basin"), new BlockItem(BLOCK, new Item.Properties()));
    public static final BlockEntityType<WoodBasinEntity> ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            id("wood_basin"), BlockEntityType.Builder.of(WoodBasinEntity::new, BLOCK).build(null));
    static final RecipeType<BasinRecipe> RECIPE = Registry.register(BuiltInRegistries.RECIPE_TYPE, id("basin"), new RecipeType<>() {
        @Override public String toString() { return id("basin").toString(); }
    });

    private WoodBasin(Properties properties) {
        super(properties);
    }

    static void register() {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id("simple_basin"), BasinRecipe.SERIALIZER);
        FluidStorage.SIDED.registerForBlockEntity((entity, side) -> entity.tank(), ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((entity, side) -> InventoryStorage.of(entity.inventory(), side), ENTITY);
    }

    @Override protected MapCodec<WoodBasin> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new WoodBasinEntity(pos, state); }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) { return SHAPE; }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        if (level.getBlockEntity(pos) instanceof WoodBasinEntity basin) {
            basin.press();
            if (entity instanceof ServerPlayer player) SQUEEZED.award(player);
        }
        super.fallOn(level, state, pos, entity, fallDistance);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof WoodBasinEntity basin)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        var tank = basin.tank();
        if (tank.getResource().getFluid() instanceof KitchenFluid drink && stack.is(drink.container())) {
            try (var transaction = Transaction.openOuter()) {
                if (tank.extract(tank.getResource(), KitchenFluid.BOTTLE, transaction) != KitchenFluid.BOTTLE) {
                    return ItemInteractionResult.CONSUME;
                }
                transaction.commit();
            }
            if (!player.isCreative()) stack.shrink(1);
            player.getInventory().placeItemBackInInventory(drink.drink().getDefaultInstance());
            level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.7F, 1);
        } else if (stack.is(Items.POTION) && stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER)) {
            try (var transaction = Transaction.openOuter()) {
                if (tank.insert(FluidVariant.of(Fluids.WATER), KitchenFluid.BOTTLE, transaction) != KitchenFluid.BOTTLE) {
                    return ItemInteractionResult.CONSUME;
                }
                transaction.commit();
            }
            if (!player.isCreative()) {
                stack.shrink(1);
                player.getInventory().placeItemBackInInventory(Items.GLASS_BOTTLE.getDefaultInstance());
            }
            level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.7F, 1);
        } else if (!FluidStorageUtil.interactWithFluidStorage(tank, player, hand)
                && !stack.is(Items.WATER_BUCKET) && !stack.is(Items.BUCKET) && !stack.is(Items.GLASS_BOTTLE)
                && !CondimentFlasks.isFlask(stack) && basin.inventory().addItem(stack.copyWithCount(1)).isEmpty()) {
            if (!player.isCreative()) stack.shrink(1);
            level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.7F, 1);
        }
        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isShiftKeyDown() || !(level.getBlockEntity(pos) instanceof WoodBasinEntity basin)) return InteractionResult.PASS;
        basin.dump();
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof WoodBasinEntity basin) basin.dump();
        super.onRemove(state, level, pos, next, moved);
    }
}
