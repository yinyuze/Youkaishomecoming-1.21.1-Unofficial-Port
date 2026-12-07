package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import vectorwing.farmersdelight.common.registry.ModEffects;

import java.util.List;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class BambooMeals {
    private static final TagKey<Item> STEAM_BLOCKER = TagKey.create(Registries.ITEM, id("steam_blocker"));
    private static final Block BAMBOO_BOWL = registerBowl("bamboo_bowl", Serving.BAMBOO, false);
    private static final Block WOOD_BOWL = registerBowl("wood_bowl", Serving.WOOD, false);
    private static final List<Block> BLOCKS = new java.util.ArrayList<>(List.of(BAMBOO_BOWL, WOOD_BOWL));

    private BambooMeals() {
    }

    static void register(List<Item> foods) {
        addMeal(foods, "tutu_congee", 8, 0.6F, new MobEffectInstance(ModEffects.COMFORT, 1200));
        addMeal(foods, "rice_powder_pork", 14, 0.8F,
                new MobEffectInstance(ModEffects.NOURISHMENT, 3000), new MobEffectInstance(ModEffects.COMFORT, 6000));
        addMeal(foods, "kaguya_hime", 14, 0.8F,
                new MobEffectInstance(ModEffects.COMFORT, 3000), new MobEffectInstance(TeaEffects.SMOOTHING, 3000));
        addServing(foods, "miso_soup", Serving.WOOD, 8, 0.5F, new MobEffectInstance(ModEffects.COMFORT, 6000));
        addServing(foods, "poor_god_soup", Serving.WOOD, 6, 0.5F,
                new FoodProperties.PossibleEffect(new MobEffectInstance(ModEffects.COMFORT, 3600), 1),
                new FoodProperties.PossibleEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.UNLUCK, 3600), 0.3F));
        addServing(foods, "seafood_miso_soup", Serving.WOOD, 12, 0.8F,
                new MobEffectInstance(ModEffects.NOURISHMENT, 6000), new MobEffectInstance(ModEffects.COMFORT, 6000));
        addServing(foods, "higan_soup", Serving.IRON, 8, 0.5F, new MobEffectInstance(ModEffects.COMFORT, 3600));
        addServing(foods, "mushroom_soup", Serving.IRON, 8, 0.8F,
                new MobEffectInstance(ModEffects.NOURISHMENT, 3600), new MobEffectInstance(ModEffects.COMFORT, 3600));
        addServing(foods, "potato_soup", Serving.IRON, 12, 0.8F,
                new MobEffectInstance(ModEffects.NOURISHMENT, 3600), new MobEffectInstance(ModEffects.COMFORT, 6000));
        addServing(foods, "borscht", Serving.IRON, 8, 0.8F,
                new MobEffectInstance(ModEffects.NOURISHMENT, 3000), new MobEffectInstance(ModEffects.COMFORT, 6000));
        addServing(foods, "power_soup", Serving.IRON, 12, 0.8F,
                new MobEffectInstance(ModEffects.NOURISHMENT, 6000), new MobEffectInstance(ModEffects.COMFORT, 6000),
                new MobEffectInstance(MobEffects.DAMAGE_BOOST, 6000, 1));
        AttackBlockCallback.EVENT.register((player, level, hand, pos, face) -> {
            if (hand != InteractionHand.MAIN_HAND || player.isSpectator()) {
                return InteractionResult.PASS;
            }
            var block = level.getBlockState(pos).getBlock();
            if (block != BAMBOO_BOWL && block != WOOD_BOWL) return InteractionResult.PASS;
            if (!level.isClientSide && level.removeBlock(pos, false)) {
                var container = block == BAMBOO_BOWL ? Items.BAMBOO : Items.BOWL;
                player.getInventory().placeItemBackInInventory(container.getDefaultInstance());
            }
            return InteractionResult.SUCCESS;
        });
    }

    public static List<Block> blocks() {
        return List.copyOf(BLOCKS);
    }

    public static boolean usesWholeRack(ItemStack stack) {
        return stack.is(STEAM_BLOCKER);
    }

    private static void addMeal(List<Item> foods, String path, int nutrition, float saturation, MobEffectInstance... effects) {
        String raw = "raw_" + path;
        var block = registerBowl(raw, Serving.BAMBOO, true);
        BLOCKS.add(block);
        foods.add(registerFood(raw, block, new Item.Properties(), Items.BAMBOO));
        addServing(foods, path, Serving.BAMBOO, nutrition, saturation, effects);
    }

    private static void addServing(List<Item> foods, String path, Serving serving, int nutrition, float saturation,
                                   MobEffectInstance... effects) {
        var probabilities = java.util.Arrays.stream(effects)
                .map(effect -> new FoodProperties.PossibleEffect(effect, 1)).toArray(FoodProperties.PossibleEffect[]::new);
        addServing(foods, path, serving, nutrition, saturation, probabilities);
    }

    private static void addServing(List<Item> foods, String path, Serving serving, int nutrition, float saturation,
                                   FoodProperties.PossibleEffect... effects) {
        var block = registerBowl(path, serving, false);
        BLOCKS.add(block);
        var food = new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation)
                .usingConvertsTo(serving.container);
        for (var effect : effects) food.effect(effect.effect(), effect.probability());
        foods.add(registerFood(path, block, new Item.Properties().food(food.build()), serving.container));
    }

    private static Block registerBowl(String path, Serving serving, boolean raw) {
        var properties = Block.Properties.of().sound(SoundType.WOOD).noOcclusion();
        if (serving == Serving.BAMBOO) properties.mapColor(MapColor.PLANT).strength(0.2F, 0.5F);
        else properties.mapColor(MapColor.WOOD).strength(0.5F, 1.0F);
        return Registry.register(BuiltInRegistries.BLOCK, id(path), new BowlBlock(properties, serving, raw));
    }

    private static Item registerFood(String path, Block block, Item.Properties properties, ItemLike container) {
        return Registry.register(BuiltInRegistries.ITEM, id(path),
                new BowlItem(block, properties.stacksTo(16).craftRemainder(container.asItem())));
    }

    private enum Serving {
        BAMBOO(Items.BAMBOO), WOOD(Items.BOWL), IRON(IronCookware.SMALL.item);

        final Item container;

        Serving(Item container) {
            this.container = container;
        }
    }

    private static final class BowlBlock extends HorizontalDirectionalBlock {
        private static final VoxelShape COOKED_X = box(2, 0, 5.5, 14, 3, 10.5);
        private static final VoxelShape COOKED_Z = box(5.5, 0, 2, 10.5, 3, 14);
        private static final VoxelShape RAW_X = box(2, 0, 5.5, 14, 5, 10.5);
        private static final VoxelShape RAW_Z = box(5.5, 0, 2, 10.5, 5, 14);
        private static final VoxelShape WOOD = box(5, 0, 5, 11, 3, 11);
        private final Serving serving;
        private final boolean raw;

        BowlBlock(Properties properties, Serving serving, boolean raw) {
            super(properties);
            this.serving = serving;
            this.raw = raw;
            registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected MapCodec<? extends BowlBlock> codec() {
            return simpleCodec(properties -> new BowlBlock(properties, serving, raw));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            if (serving == Serving.IRON) return IronCookware.SMALL.shape;
            if (serving == Serving.WOOD) return WOOD;
            boolean alongX = state.getValue(FACING).getAxis() == Direction.Axis.Z;
            return raw ? alongX ? RAW_X : RAW_Z : alongX ? COOKED_X : COOKED_Z;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
            return eat(state, level, pos, player);
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                                  InteractionHand hand, BlockHitResult hit) {
            if (!stack.is(IronCookware.SPOON)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            return eat(state, level, pos, player).consumesAction()
                    ? ItemInteractionResult.sidedSuccess(level.isClientSide) : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        private InteractionResult eat(BlockState state, Level level, BlockPos pos, Player player) {
            var meal = asItem().getDefaultInstance();
            var food = meal.get(DataComponents.FOOD);
            if (food == null || !player.canEat(food.canAlwaysEat())) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide) {
                player.eat(level, meal, food);
                var empty = switch (serving) {
                    case BAMBOO -> BAMBOO_BOWL;
                    case WOOD -> WOOD_BOWL;
                    case IRON -> IronCookware.SMALL.empty;
                };
                level.setBlockAndUpdate(pos, empty.defaultBlockState().setValue(FACING, state.getValue(FACING)));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    private static final class BowlItem extends BlockItem {
        BowlItem(Block block, Properties properties) {
            super(block, properties);
        }

        @Override
        public InteractionResult place(BlockPlaceContext context) {
            return context.getPlayer() == null || context.getPlayer().isShiftKeyDown() ? super.place(context) : InteractionResult.PASS;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable("youkaishomecoming.tooltip.place").withStyle(ChatFormatting.GRAY));
            CuisineFood.addEffectTooltips(stack, tooltip);
        }
    }
}

