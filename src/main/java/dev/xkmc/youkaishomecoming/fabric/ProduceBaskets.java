package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import vectorwing.farmersdelight.common.registry.ModItems;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class ProduceBaskets {
    private static final int CAPACITY = 11;
    private static final IntegerProperty COUNT = IntegerProperty.create("count", 1, CAPACITY);
    private static final Block EMPTY = Registry.register(BuiltInRegistries.BLOCK, id("short_basket"), new Basket(properties()));
    private static final Map<Item, FilledBasket> FILLED = new LinkedHashMap<>();

    private ProduceBaskets() {
    }

    static void register(List<Item> utensils) {
        addItem("short_basket", EMPTY, utensils);
        register("apple", Items.APPLE, utensils);
        register("golden_apple", Items.GOLDEN_APPLE, utensils);
        register("cabbage", ModItems.CABBAGE.get(), utensils);
        register("carrot", Items.CARROT, utensils);
        register("golden_carrot", Items.GOLDEN_CARROT, utensils);
        register("cucumber", CucumberGarden.FRUIT, utensils);
    }

    public static List<Block> blocks() {
        var result = new java.util.ArrayList<Block>();
        result.add(EMPTY);
        result.addAll(FILLED.values());
        return result;
    }

    private static void register(String name, Item produce, List<Item> utensils) {
        String path = name + "_basket";
        var block = Registry.register(BuiltInRegistries.BLOCK, id(path), new FilledBasket(properties(), produce));
        FILLED.put(produce, block);
        addItem(path, block, utensils);
    }

    private static void addItem(String path, Block block, List<Item> utensils) {
        utensils.add(Registry.register(BuiltInRegistries.ITEM, id(path), new BlockItem(block, new Item.Properties())));
    }

    private static Block.Properties properties() {
        return Block.Properties.ofFullCopy(Blocks.BAMBOO_SLAB).noOcclusion();
    }

    private static class Basket extends HorizontalDirectionalBlock {
        private static final MapCodec<Basket> CODEC = simpleCodec(Basket::new);
        private static final VoxelShape SHAPE = box(0, 0, 0, 16, 8, 16);

        Basket(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
        }

        @Override protected MapCodec<? extends Basket> codec() { return CODEC; }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                  Player player, InteractionHand hand, BlockHitResult hit) {
            var filled = FILLED.get(stack.getItem());
            if (filled == null || stack.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (!level.isClientSide) {
                stack.shrink(1);
                level.setBlockAndUpdate(pos, filled.defaultBlockState().setValue(FACING, state.getValue(FACING)).setValue(COUNT, 1));
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    private static final class FilledBasket extends Basket {
        private final Item produce;

        FilledBasket(Properties properties, Item produce) {
            super(properties);
            this.produce = produce;
            registerDefaultState(defaultBlockState().setValue(COUNT, CAPACITY));
        }

        @Override
        protected MapCodec<? extends Basket> codec() {
            return simpleCodec(properties -> new FilledBasket(properties, produce));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(COUNT);
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                  Player player, InteractionHand hand, BlockHitResult hit) {
            int count = state.getValue(COUNT);
            if (!stack.is(produce) || count == CAPACITY) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (!level.isClientSide) {
                stack.shrink(1);
                level.setBlockAndUpdate(pos, state.setValue(COUNT, count + 1));
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
            if (!level.isClientSide) {
                int count = state.getValue(COUNT);
                level.setBlockAndUpdate(pos, count == 1 ? EMPTY.defaultBlockState().setValue(FACING, state.getValue(FACING))
                        : state.setValue(COUNT, count - 1));
                player.getInventory().placeItemBackInInventory(produce.getDefaultInstance());
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }
}

