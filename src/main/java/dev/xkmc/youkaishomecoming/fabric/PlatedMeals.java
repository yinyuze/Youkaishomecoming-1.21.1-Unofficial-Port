package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import vectorwing.farmersdelight.common.registry.ModEffects;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class PlatedMeals {
    private enum Saucer implements StringRepresentable {
        SAUCER_1(6), SAUCER_2(3), SAUCER_3(3), SAUCER_4(1);
        final VoxelShape shape;
        Saucer(int height) { shape = Block.box(2, 0, 2, 14, height, 14); }
        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
    }

    private static final EnumProperty<Saucer> TYPE = EnumProperty.create("type", Saucer.class);
    private static final List<Block> BLOCKS = new ArrayList<>();
    private static final Block SAUCER = block("saucer", new EmptyPlate(properties()));
    private static final Item DISH = Registry.register(BuiltInRegistries.ITEM, id("saucer"), new BlockItem(SAUCER, new Item.Properties()));

    static void register(List<Item> foods) {
        foods.add(Registry.register(BuiltInRegistries.ITEM, id("clay_saucer"), new Item(new Item.Properties())));
        foods.add(DISH);
        var nourish = new MobEffectInstance(ModEffects.NOURISHMENT, 3600);
        var comfort = new MobEffectInstance(ModEffects.COMFORT, 3600);
        add(foods, "bamboo_mizuyokan", Saucer.SAUCER_1, 6, 6, 0.6F, comfort);
        add(foods, "dried_fish", Saucer.SAUCER_2, 3, 8, 0.8F, nourish);
        add(foods, "imitation_bear_paw", Saucer.SAUCER_4, 3, 12, 0.8F, nourish, comfort,
                new MobEffectInstance(MobEffects.DAMAGE_BOOST, 3600, 1), new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 3600));
        add(foods, "pastitsio", Saucer.SAUCER_2, 3, 12, 0.8F, nourish, comfort);
        add(foods, "sauce_grilled_fish", Saucer.SAUCER_4, 3, 12, 0.8F, nourish, comfort);
        add(foods, "stinky_tofu", Saucer.SAUCER_1, 6, 8, 0.6F, nourish);
        add(foods, "tofu_burger", Saucer.SAUCER_2, 3, 8, 0.6F, comfort);
        add(foods, "seven_colored_yokan", Saucer.SAUCER_1, 6, 8, 0.8F, nourish, comfort,
                new MobEffectInstance(LunarGarden.PHANTOM, 3600, 1));
        add(foods, "bloody_flesh", Saucer.SAUCER_1, 3, 6, 0.8F, true);
    }

    public static List<Block> blocks() { return List.copyOf(BLOCKS); }

    private static Block.Properties properties() {
        return Block.Properties.ofFullCopy(Blocks.LIGHT_GRAY_WOOL).instabreak().noOcclusion().pushReaction(PushReaction.DESTROY);
    }

    private static Block block(String name, Block block) {
        BLOCKS.add(Registry.register(BuiltInRegistries.BLOCK, id(name), block));
        return block;
    }

    private static void add(List<Item> foods, String name, Saucer type, int height, int nutrition, float saturation,
                            MobEffectInstance... effects) {
        add(foods, name, type, height, nutrition, saturation, false, effects);
    }

    private static void add(List<Item> foods, String name, Saucer type, int height, int nutrition, float saturation,
                            boolean flesh, MobEffectInstance... effects) {
        var meal = block(name, new FoodPlate(properties(), type, height, flesh));
        var food = new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).usingConvertsTo(DISH);
        for (var effect : effects) food.effect(effect, 1);
        var item = new BlockItem(meal, new Item.Properties().food(food.build()).craftRemainder(DISH)) {
            @Override public Component getName(ItemStack stack) {
                return flesh ? FleshFoods.fleshName(getDescriptionId(stack)) : super.getName(stack);
            }
            @Override public InteractionResult place(BlockPlaceContext context) {
                return context.getPlayer() != null && !context.getPlayer().isShiftKeyDown() ? InteractionResult.PASS : super.place(context);
            }
            @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
                tooltip.add(Component.translatable("youkaishomecoming.tooltip.place").withStyle(ChatFormatting.GRAY));
                CuisineFood.addEffectTooltips(stack, tooltip);
                if (flesh) ItemDescriptions.addFleshTaste(tooltip);
            }
        };
        foods.add(Registry.register(BuiltInRegistries.ITEM, id(name), item));
    }

    private abstract static class Plate extends HorizontalDirectionalBlock {
        Plate(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> states) { states.add(FACING); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        }
        @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) { return level.getBlockState(pos.below()).isSolid(); }
        @Override protected BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos neighbor) {
            return side == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
                    : super.updateShape(state, side, other, level, pos, neighbor);
        }
    }

    private static final class EmptyPlate extends Plate {
        EmptyPlate(Properties properties) { super(properties); }
        @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return simpleCodec(EmptyPlate::new); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> states) { super.createBlockStateDefinition(states); states.add(TYPE); }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) { return state.getValue(TYPE).shape; }
    }

    private static final class FoodPlate extends Plate {
        private final Saucer type;
        private final int height;
        private final VoxelShape shape;
        private final boolean flesh;
        FoodPlate(Properties properties, Saucer type, int height, boolean flesh) {
            super(properties);
            this.type = type;
            this.height = height;
            this.flesh = flesh;
            shape = box(2, 0, 2, 14, height, 14);
        }
        @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return simpleCodec(props -> new FoodPlate(props, type, height, flesh)); }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) { return shape; }
        @Override public net.minecraft.network.chat.MutableComponent getName() {
            return flesh ? FleshFoods.fleshName(getDescriptionId()) : super.getName();
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!player.canEat(false)) return InteractionResult.PASS;
            if (!level.isClientSide) {
                var meal = asItem().getDefaultInstance();
                player.eat(level, meal, meal.get(DataComponents.FOOD));
                level.setBlockAndUpdate(pos, SAUCER.defaultBlockState().setValue(TYPE, type).setValue(FACING, state.getValue(FACING)));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }
}
