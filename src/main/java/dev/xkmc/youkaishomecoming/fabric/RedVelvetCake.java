package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

final class RedVelvetCake extends CakeBlock {
    private static final MapCodec<CakeBlock> CODEC = simpleCodec(RedVelvetCake::new);
    private static final Map<Block, Candled> CANDLES = new HashMap<>();
    private static Item slice;

    private RedVelvetCake(Properties properties) { super(properties); }
    @Override public MapCodec<CakeBlock> codec() { return CODEC; }

    static void register(List<Item> foods) {
        slice = FleshFoods.add(foods, "red_velvet_slice", 1, 0.8F, false);
        var base = Registry.register(BuiltInRegistries.BLOCK, id("red_velvet"), new RedVelvetCake(cakeProperties()));
        foods.add(Registry.register(BuiltInRegistries.ITEM, id("red_velvet"), new BlockItem(base, new Item.Properties())));
        registerCandle("", Blocks.CANDLE, base);
        for (var dye : DyeColor.values()) {
            String color = dye.getName() + "_";
            registerCandle(color, BuiltInRegistries.BLOCK.get(ResourceLocation.withDefaultNamespace(color + "candle")), base);
        }
    }

    private static Properties cakeProperties() {
        return Properties.of().mapColor(MapColor.COLOR_RED).forceSolidOn().strength(0.5F)
                .sound(SoundType.WOOL).pushReaction(PushReaction.DESTROY);
    }

    private static void registerCandle(String prefix, Block candle, RedVelvetCake base) {
        var block = Registry.register(BuiltInRegistries.BLOCK, id(prefix + "red_velvet_candle_cake"),
                new Candled(cakeProperties().lightLevel(state -> state.getValue(AbstractCandleBlock.LIT) ? 3 : 0), base, candle));
        CANDLES.put(candle, block);
    }

    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                       Player player, InteractionHand hand, BlockHitResult hit) {
        var cake = CANDLES.get(Block.byItem(stack.getItem()));
        if (cake != null && state.getValue(BITES) == 0) {
            if (!level.isClientSide) {
                if (!player.isCreative()) stack.shrink(1);
                level.playSound(null, pos, SoundEvents.CAKE_ADD_CANDLE, SoundSource.BLOCKS, 1, 1);
                level.setBlockAndUpdate(pos, cake.defaultBlockState());
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
                player.awardStat(Stats.ITEM_USED.get(cake.candle.asItem()));
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.is(FleshFoods.KNIVES)) {
            if (!level.isClientSide) {
                popResource(level, pos, slice.getDefaultInstance());
                takeSlice(state, level, pos, player);
                level.playSound(null, pos, SoundEvents.WOOL_BREAK, SoundSource.PLAYERS, 0.8F, 0.8F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return eatSlice(state, level, pos, player);
    }

    private InteractionResult eatSlice(BlockState state, Level level, BlockPos pos, Player player) {
        if (!player.canEat(false)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            player.awardStat(Stats.EAT_CAKE_SLICE);
            var food = slice.getDefaultInstance();
            player.eat(level, food, FleshFoods.foodFor(food, player));
            FleshFoods.advance(player);
            level.gameEvent(player, GameEvent.EAT, pos);
            takeSlice(state, level, pos, player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private void takeSlice(BlockState state, Level level, BlockPos pos, Player player) {
        int bites = state.getValue(BITES);
        if (bites < MAX_BITES) level.setBlockAndUpdate(pos, state.setValue(BITES, bites + 1));
        else {
            level.removeBlock(pos, false);
            level.gameEvent(player, GameEvent.BLOCK_DESTROY, pos);
        }
    }

    private static final class Candled extends AbstractCandleBlock {
        private static final VoxelShape SHAPE = Shapes.or(box(1, 0, 1, 15, 8, 15), box(7, 8, 7, 9, 14, 9));
        private final RedVelvetCake cake;
        private final Block candle;

        Candled(Properties properties, RedVelvetCake cake, Block candle) {
            super(properties);
            this.cake = cake;
            this.candle = candle;
            registerDefaultState(defaultBlockState().setValue(LIT, false));
        }

        @Override protected MapCodec<? extends AbstractCandleBlock> codec() {
            return simpleCodec(properties -> new Candled(properties, cake, candle));
        }
        @Override protected Iterable<Vec3> getParticleOffsets(BlockState state) { return List.of(new Vec3(0.5, 1.0, 0.5)); }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> states) { states.add(LIT); }
        @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) { return level.getBlockState(pos.below()).isSolid(); }
        @Override protected BlockState updateShape(BlockState state, Direction direction, BlockState other, LevelAccessor level, BlockPos pos, BlockPos neighbor) {
            return direction == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
                    : super.updateShape(state, direction, other, level, pos, neighbor);
        }
        @Override protected int getAnalogOutputSignal(BlockState state, Level world, BlockPos pos) { return FULL_CAKE_SIGNAL; }
        @Override protected boolean hasAnalogOutputSignal(BlockState state) { return true; }
        @Override public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) { return cake.asItem().getDefaultInstance(); }

        @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                           Player player, InteractionHand hand, BlockHitResult hit) {
            if (stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE)) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            return eat(state, level, pos, player).consumesAction() ? ItemInteractionResult.sidedSuccess(level.isClientSide)
                    : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (state.getValue(LIT) && player.getMainHandItem().isEmpty() && hit.getLocation().y - pos.getY() > 0.5) {
                if (!level.isClientSide) extinguish(player, state, level, pos);
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            return eat(state, level, pos, player);
        }

        private InteractionResult eat(BlockState state, Level level, BlockPos pos, Player player) {
            var result = cake.eatSlice(cake.defaultBlockState(), level, pos, player);
            if (!level.isClientSide && result.consumesAction()) dropResources(state, level, pos);
            return result;
        }
    }
}
