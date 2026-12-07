package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import vectorwing.farmersdelight.common.block.FeastBlock;
import vectorwing.farmersdelight.common.registry.ModEffects;

import java.util.List;
import java.util.function.Supplier;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class FeastMeals {
    private static final VoxelShape OPEN_CHEST_SHAPE = Block.box(1, 0, 1, 15, 10, 15);
    private static final VoxelShape CLOSED_CHEST_SHAPE = Block.box(1, 0, 1, 15, 14, 15);
    private static final VoxelShape[] FLESH_SHAPES = fleshShapes();
    public static final Block SURPRISE = registerBlock("heart_throbbing_surprise",
            new Feast(properties(), () -> BuiltInRegistries.ITEM.get(id("bowl_of_heart_throbbing_surprise")), false));
    public static final Block CHEST = registerBlock("chest_of_heart_throbbing_surprise", new SurpriseChest(properties()));
    public static final Block FLESH = registerBlock("flesh_feast",
            new Feast(properties(), () -> BuiltInRegistries.ITEM.get(id("bowl_of_flesh_feast")), true));

    private FeastMeals() {}

    static void register(List<Item> foods) {
        var nourishment = new MobEffectInstance(ModEffects.NOURISHMENT, 6000);
        var comfort = new MobEffectInstance(ModEffects.COMFORT, 6000);
        CookedFoods.add(foods, "bowl_of_heart_throbbing_surprise", 12, 0.8F, false, Items.BOWL,
                nourishment, comfort, new MobEffectInstance(LunarGarden.PHANTOM, 2400, 1));
        FleshFoods.add(foods, "bowl_of_flesh_feast", 5, 0.8F, false, Items.BOWL, nourishment, comfort);
        FleshFoods.add(foods, "flesh_dumplings", 2, 0.8F, false,
                new MobEffectInstance(ModEffects.NOURISHMENT, 2400), new MobEffectInstance(ModEffects.COMFORT, 2400));
        FleshFoods.add(foods, "flesh_stew", 7, 0.8F, false, Items.BOWL, nourishment, comfort);
        var can = Registry.register(BuiltInRegistries.ITEM, id("can"), new Item(new Item.Properties()));
        foods.add(can);
        FleshFoods.add(foods, "canned_flesh", 4, 0.8F, true, can);
        FleshFoods.add(foods, "flesh_chocolate_mousse", 3, 0.5F, true);
        FleshFoods.add(foods, "scarlet_devil_cake", 4, 0.5F, true);
        foods.add(Registry.register(BuiltInRegistries.ITEM, id("raw_flesh_feast"), new Item(new Item.Properties().stacksTo(1)) {
            @Override public Component getName(ItemStack stack) { return FleshFoods.fleshName(getDescriptionId(stack)); }
        }));
        foods.add(Registry.register(BuiltInRegistries.ITEM, id("flesh_feast"), new BlockItem(FLESH, new Item.Properties().stacksTo(1)) {
            @Override public Component getName(ItemStack stack) { return FleshFoods.fleshName(getDescriptionId(stack)); }
        }));
        foods.add(Registry.register(BuiltInRegistries.ITEM, id("chest_of_heart_throbbing_surprise"), new BlockItem(CHEST, new Item.Properties())));
    }

    private static Block.Properties properties() {
        return Block.Properties.ofFullCopy(Blocks.BROWN_WOOL).noOcclusion();
    }

    private static Block registerBlock(String name, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK, id(name), block);
    }

    private static VoxelShape[] fleshShapes() {
        int[] heights = {4, 5, 6, 7, 9};
        var shapes = new VoxelShape[heights.length];
        var rim = Shapes.join(Block.box(4, 2, 4, 12, 8, 12), Block.box(5, 2, 5, 11, 9, 11), BooleanOp.ONLY_FIRST);
        for (int i = 0; i < shapes.length; i++) shapes[i] = Shapes.or(Block.box(1, 0, 1, 15, 2, 15), rim,
                Block.box(5, 2, 5, 11, heights[i], 11));
        return shapes;
    }

    private static final class Feast extends FeastBlock {
        private final boolean flesh;

        Feast(Properties properties, Supplier<Item> serving, boolean flesh) {
            super(properties, serving, true);
            this.flesh = flesh;
        }

        @Override public MutableComponent getName() {
            return flesh ? FleshFoods.fleshName(getDescriptionId()) : super.getName();
        }

        @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return flesh ? FLESH_SHAPES[state.getValue(SERVINGS)] : OPEN_CHEST_SHAPE;
        }
    }

    private static final class SurpriseChest extends HorizontalDirectionalBlock {
        SurpriseChest(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
        }

        @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return simpleCodec(SurpriseChest::new); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return CLOSED_CHEST_SHAPE;
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            var face = context.getClickedFace();
            return defaultBlockState().setValue(FACING, !context.replacingClickedOnBlock() && face.getAxis().isHorizontal()
                    ? face : context.getHorizontalDirection().getOpposite());
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide) level.setBlockAndUpdate(pos, SURPRISE.defaultBlockState().setValue(FeastBlock.FACING, state.getValue(FACING)));
            return InteractionResult.SUCCESS;
        }
    }
}
