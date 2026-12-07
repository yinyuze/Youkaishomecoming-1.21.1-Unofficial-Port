package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

public final class IronCookware {
    static final PlayerActionTrigger COOKED = PlayerActionTrigger.register("cooking");
    private static final PlayerActionTrigger SERVED = PlayerActionTrigger.register("pot_grab");

    static final RecipeType<IronPotRecipe> RECIPE = Registry.register(BuiltInRegistries.RECIPE_TYPE, id("pot_cooking"),
            new RecipeType<>() {
                @Override public String toString() { return id("pot_cooking").toString(); }
            });
    static final RecipeType<SoupBaseRecipe> SOUP = Registry.register(BuiltInRegistries.RECIPE_TYPE, id("soup_base"),
            new RecipeType<>() {
                @Override public String toString() { return id("soup_base").toString(); }
            });
    static final Item SPOON = Registry.register(BuiltInRegistries.ITEM, id("big_spoon"), new Spoon());
    static final Vessel SMALL = new Vessel("small_iron_pot", Block.box(4, 0, 4, 12, 4, 12), KitchenFluid.BOTTLE);
    static final Vessel SHORT = new Vessel("short_iron_pot", Block.box(2, 0, 2, 14, 6, 14), KitchenFluid.BOTTLE);
    static final Vessel STOCK = new Vessel("stockpot", Block.box(1, 0, 1, 15, 15, 15), FluidConstants.BUCKET);
    static final List<Vessel> VESSELS = List.of(SMALL, SHORT, STOCK);

    static void register(List<Item> utensils) {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id("unordered_cooking"), IronPotRecipe.SERIALIZER);
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id("immediate_soup"), SoupBaseRecipe.SERIALIZER);
        for (var vessel : VESSELS) {
            utensils.add(vessel.item);
            ItemStorage.SIDED.registerForBlockEntity((pot, side) -> side == Direction.DOWN ? null
                    : FilteringStorage.insertOnlyOf(InventoryStorage.of(pot.inventory(), side)), vessel.entity);
        }
        utensils.add(SPOON);
        AttackBlockCallback.EVENT.register((player, level, hand, pos, side) -> {
            if (hand != InteractionHand.MAIN_HAND || player.isSpectator()
                    || !(level.getBlockState(pos).getBlock() instanceof PotBlock pot) || pot.active) return InteractionResult.PASS;
            if (!level.isClientSide && level.removeBlock(pos, false)) {
                player.getInventory().placeItemBackInInventory(pot.vessel.item.getDefaultInstance());
            }
            return InteractionResult.SUCCESS;
        });
    }

    static void registerMeals(List<Item> foods) {
        addMeal(foods, "cod_stew", SHORT, vectorwing.farmersdelight.common.registry.ModItems.BAKED_COD_STEW.get());
        addMeal(foods, "shirayuki", SHORT, BuiltInRegistries.ITEM.get(id("shirayuki")));
        addMeal(foods, "han_palace", SHORT, BuiltInRegistries.ITEM.get(id("han_palace")));
        addMeal(foods, "tofu_crab_stew", SHORT, BuiltInRegistries.ITEM.get(id("tofu_crab_stew")));
        for (String name : List.of("miso_soup", "seafood_miso_soup", "mushroom_soup", "potato_soup", "borscht", "power_soup")) {
            addMeal(foods, name, STOCK, BuiltInRegistries.ITEM.get(id(name)));
        }
    }

    private static void addMeal(List<Item> foods, String name, Vessel vessel, Item dish) {
        var path = id("pot_of_" + name);
        var pot = Registry.register(BuiltInRegistries.BLOCK, path, servedPot(
                Block.Properties.ofFullCopy(Blocks.CAULDRON).sound(SoundType.LANTERN).noOcclusion(), vessel, dish));
        foods.add(Registry.register(BuiltInRegistries.ITEM, path, new BlockItem(pot, new Item.Properties().craftRemainder(vessel.item))));
    }

    private static ServedPot servedPot(Block.Properties properties, Vessel vessel, Item dish) {
        return vessel == SHORT ? new ServedPot(properties, vessel, dish) {
            @Override net.minecraft.world.level.block.state.properties.IntegerProperty servings() { return SERVE_TWO; }
        } : new ServedPot(properties, vessel, dish);
    }

    public static List<BlockEntityType<IronPotEntity>> entities() {
        return VESSELS.stream().map(vessel -> vessel.entity).toList();
    }

    public static Item hintedItem(BlockState state) {
        return switch (state.getBlock()) {
            case PotBlock pot when !pot.active -> Items.WATER_BUCKET;
            case ServedPot pot -> pot.dish.getCraftingRemainingItem();
            default -> null;
        };
    }

    public static List<Block> blocks() {
        var blocks = new ArrayList<Block>();
        VESSELS.forEach(vessel -> blocks.addAll(List.of(vessel.empty, vessel.active)));
        for (var block : BuiltInRegistries.BLOCK) if (block instanceof ServedPot) blocks.add(block);
        return blocks;
    }

    static final class Vessel {
        final Item item;
        final Block empty;
        final Block active;
        final BlockEntityType<IronPotEntity> entity;
        final VoxelShape shape;
        final long water;

        Vessel(String path, VoxelShape shape, long water) {
            this.shape = shape;
            this.water = water;
            var props = Block.Properties.ofFullCopy(Blocks.CAULDRON).sound(SoundType.METAL).noOcclusion();
            empty = Registry.register(BuiltInRegistries.BLOCK, id(path), new PotBlock(props, this, false));
            active = Registry.register(BuiltInRegistries.BLOCK, id("cooking_" + path), new PotBlock(props, this, true));
            item = Registry.register(BuiltInRegistries.ITEM, id(path), new BlockItem(empty, new Item.Properties()));
            entity = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("cooking_" + path),
                    BlockEntityType.Builder.of((pos, state) -> new IronPotEntity(this, pos, state), active).build(null));
        }
    }

    private static final class Spoon extends Item {
        Spoon() {
            super(new Item.Properties().stacksTo(1).attributes(ItemAttributeModifiers.builder().add(
                    Attributes.BLOCK_INTERACTION_RANGE, new AttributeModifier(id("big_spoon"), 2, AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.HAND).build()));
        }

        @Override public InteractionResult useOn(UseOnContext context) {
            var level = context.getLevel();
            var pos = context.getClickedPos();
            var state = level.getBlockState(pos);
            var target = state.is(Blocks.CAULDRON) ? STOCK.empty : state.is(Blocks.WATER_CAULDRON) ? STOCK.active : null;
            if (target == null) return super.useOn(context);
            if (!level.isClientSide) {
                level.setBlockAndUpdate(pos, target.defaultBlockState());
                context.getItemInHand().shrink(1);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    private static class ServedPot extends net.minecraft.world.level.block.HorizontalDirectionalBlock {
        static final net.minecraft.world.level.block.state.properties.IntegerProperty SERVE_TWO =
                net.minecraft.world.level.block.state.properties.IntegerProperty.create("serve", 1, 2);
        private static final net.minecraft.world.level.block.state.properties.IntegerProperty SERVE_FOUR =
                net.minecraft.world.level.block.state.properties.IntegerProperty.create("serve", 1, 4);
        private final Vessel vessel;
        private final Item dish;

        ServedPot(Properties properties, Vessel vessel, Item dish) {
            super(properties);
            this.vessel = vessel;
            this.dish = dish;
            registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(servings(), vessel == SHORT ? 2 : 4));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> states) {
            states.add(FACING, servings());
        }

        net.minecraft.world.level.block.state.properties.IntegerProperty servings() {
            return SERVE_FOUR;
        }

        @Override protected MapCodec<? extends net.minecraft.world.level.block.HorizontalDirectionalBlock> codec() {
            return simpleCodec(props -> servedPot(props, vessel, dish));
        }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) { return vessel.shape; }
        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
            return eat(state, level, pos, player);
        }
        @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                           Player player, InteractionHand hand, BlockHitResult hit) {
            if (stack.is(dish.getCraftingRemainingItem())) {
                if (!level.isClientSide) {
                    if (!player.isCreative()) stack.shrink(1);
                    player.getInventory().placeItemBackInInventory(dish.getDefaultInstance());
                    serve(state, level, pos);
                    if (player instanceof ServerPlayer server) SERVED.award(server);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            if (stack.is(SPOON) && eat(state, level, pos, player).consumesAction()) return ItemInteractionResult.sidedSuccess(level.isClientSide);
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        private InteractionResult eat(BlockState state, Level level, BlockPos pos, Player player) {
            var meal = dish.getDefaultInstance();
            var food = meal.get(DataComponents.FOOD);
            if (food == null || !player.canEat(food.canAlwaysEat())) return InteractionResult.PASS;
            if (!level.isClientSide) {
                player.eat(level, meal, food);
                serve(state, level, pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        private void serve(BlockState state, Level level, BlockPos pos) {
            int remaining = state.getValue(servings());
            level.setBlockAndUpdate(pos, remaining == 1 ? vessel.empty.defaultBlockState().setValue(FACING, state.getValue(FACING))
                    : state.setValue(servings(), remaining - 1));
        }
    }

    private static final class PotBlock extends BaseEntityBlock {
        private final Vessel vessel;
        private final boolean active;

        PotBlock(Properties properties, Vessel vessel, boolean active) {
            super(properties);
            this.vessel = vessel;
            this.active = active;
            registerDefaultState(defaultBlockState().setValue(HORIZONTAL_FACING, Direction.NORTH));
        }

        @Override protected MapCodec<? extends BaseEntityBlock> codec() {
            return simpleCodec(props -> new PotBlock(props, vessel, active));
        }
        @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> states) { states.add(HORIZONTAL_FACING); }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) { return vessel.shape; }
        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
        }
        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return active ? new IronPotEntity(vessel, pos, state) : null; }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return active ? createTickerHelper(type, vessel.entity, (world, pos, current, pot) -> pot.tick()) : null;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!active || !player.isShiftKeyDown()) return InteractionResult.PASS;
            if (!level.isClientSide) level.setBlockAndUpdate(pos, vessel.empty.defaultBlockState().setValue(HORIZONTAL_FACING, state.getValue(HORIZONTAL_FACING)));
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                  Player player, InteractionHand hand, BlockHitResult hit) {
            if (!active) {
                if (!useWater(player, hand, stack, vessel.water, !level.isClientSide)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
                if (!level.isClientSide) level.setBlockAndUpdate(pos, vessel.active.defaultBlockState().setValue(HORIZONTAL_FACING, state.getValue(HORIZONTAL_FACING)));
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            if (player.isShiftKeyDown()) {
                useWithoutItem(state, level, pos, player, hit);
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
            if (!(level.getBlockEntity(pos) instanceof IronPotEntity pot) || !pot.tryAdd(stack, !level.isClientSide)) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (!level.isClientSide) {
                if (player instanceof ServerPlayer server) pot.setCook(server);
                if (!player.isCreative()) {
                    if (CondimentFlasks.isFlask(stack)) {
                        var remainder = CondimentFlasks.useServing(stack.split(1));
                        player.setItemInHand(hand, remainder);
                        if (!stack.isEmpty()) player.getInventory().placeItemBackInInventory(stack);
                    } else {
                        var remainder = stack.getItem().getCraftingRemainingItem();
                        stack.shrink(1);
                        if (remainder != null) player.getInventory().placeItemBackInInventory(remainder.getDefaultInstance());
                    }
                }
                level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.8F, 1);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
            if (active && !state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof IronPotEntity pot) pot.dropUnused();
            super.onRemove(state, level, pos, next, moved);
        }

        @Override
        public void fallOn(Level level, BlockState state, BlockPos pos, net.minecraft.world.entity.Entity entity, float distance) {
            if (!level.isClientSide && active && entity instanceof net.minecraft.world.entity.item.ItemEntity dropped
                    && level.getBlockEntity(pos) instanceof IronPotEntity pot) {
                var stack = dropped.getItem();
                while (!stack.isEmpty() && pot.tryAdd(stack, true)) stack.shrink(1);
                if (stack.isEmpty()) dropped.discard();
            }
            super.fallOn(level, state, pos, entity, distance);
        }

        private boolean useWater(Player player, InteractionHand hand, ItemStack stack, long amount, boolean server) {
            if (stack.is(Items.WATER_BUCKET)) {
                if (server && !player.isCreative()) player.setItemInHand(hand, Items.BUCKET.getDefaultInstance());
                return true;
            }
            if (stack.is(Items.POTION) && amount <= KitchenFluid.BOTTLE
                    && stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER)) {
                if (server && !player.isCreative()) {
                    stack.shrink(1);
                    player.getInventory().placeItemBackInInventory(Items.GLASS_BOTTLE.getDefaultInstance());
                }
                return true;
            }
            var storage = ContainerItemContext.ofPlayerHand(player, hand).find(FluidStorage.ITEM);
            if (storage == null) return false;
            try (var transaction = Transaction.openOuter()) {
                if (storage.extract(FluidVariant.of(Fluids.WATER), amount, transaction) != amount) return false;
                if (server && !player.isCreative()) transaction.commit();
                return true;
            }
        }
    }
}
