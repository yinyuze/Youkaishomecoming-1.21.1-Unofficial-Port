package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.core.BlockPos;

import java.util.List;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

final class GrapeGarden {
    private static final IntegerProperty FRUIT_AGE = IntegerProperty.create("age", 5, 9);
    static final PlayerActionTrigger CUT = Registry.register(BuiltInRegistries.TRIGGER_TYPES, id("grape_cut"), new PlayerActionTrigger());
    static final PlayerActionTrigger HARVEST = Registry.register(BuiltInRegistries.TRIGGER_TYPES, id("grape_harvest"), new PlayerActionTrigger());
    private static final List<Vines> VARIETIES = List.of(new Vines("red_grape"), new Vines("black_grape"), new Vines("white_grape"));

    static void register(List<Item> crops) {
        for (var grapes : VARIETIES) {
            crops.addAll(List.of(grapes.seed, grapes.fruit, grapes.wildItem));
            var compost = CompostingChanceRegistry.INSTANCE;
            compost.add(grapes.seed, 0.3F);
            compost.add(grapes.fruit, 0.5F);
            compost.add(grapes.wildItem, 0.65F);
            HomecomingFood.addWildCropFeature(grapes.name);
        }
        crops.add(item("raisin", new Item(new Item.Properties()
                .food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.6F).fast().build()))));
    }

    static List<Block> blocks() {
        return VARIETIES.stream().flatMap(grapes ->
                java.util.stream.Stream.of(grapes.crop, grapes.wild, grapes.trunk, grapes.center, grapes.branch, grapes.hanging)).toList();
    }

    private static Item item(String path, Item item) {
        return Registry.register(BuiltInRegistries.ITEM, id(path), item);
    }

    private static <T extends Block> T block(String path, T block) {
        return Registry.register(BuiltInRegistries.BLOCK, id(path), block);
    }

    static final class Vines {
        final String name;
        final Item seed;
        final Item fruit;
        final Block wild;
        final Item wildItem;
        final GrapeCropBlock crop;
        final VineTrunkBlock trunk;
        final CenterCropVineBlock center;
        final BranchCropVineBlock branch;
        final VineFruitBlock hanging;

        Vines(String name) {
            this.name = name;
            crop = block(name, new GrapeCropBlock(Block.Properties.ofFullCopy(Blocks.WHEAT), this));
            seed = item(name + "_seeds", new ItemNameBlockItem(crop, new Item.Properties()));
            fruit = item(name, new Item(new Item.Properties()
                    .food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).build())));
            wild = block("wild_" + name, new WildGrape(Block.Properties.ofFullCopy(Blocks.DANDELION), name.equals("black_grape")));
            wildItem = item("wild_" + name, new BlockItem(wild, new Item.Properties()));
            trunk = block(name + "_trunk", new Trunk(Block.Properties.of().mapColor(MapColor.PLANT)
                    .noCollission().strength(1).sound(SoundType.CROP).pushReaction(PushReaction.DESTROY)));
            center = block(name + "_vines", new Center(Block.Properties.ofFullCopy(Blocks.WHEAT)));
            branch = block(name + "_branches", new Branch(Block.Properties.ofFullCopy(Blocks.WHEAT)));
            hanging = block(name + "_fruits", new HangingGrapes(Block.Properties.of().mapColor(MapColor.PLANT)
                    .noCollission().sound(SoundType.CROP).pushReaction(PushReaction.DESTROY)));
        }

        private final class Trunk extends VineTrunkBlock {
            Trunk(Properties properties) { super(properties, Vines.this.seed); }
            @Override protected CenterCropVineBlock getTop() { return center; }
            @Override protected MapCodec<? extends BushBlock> codec() { return simpleCodec(Trunk::new); }
        }

        private final class Center extends CenterCropVineBlock {
            Center(Properties properties) { super(properties); }
            @Override protected VineTrunkBlock getTrunk() { return trunk; }
            @Override protected BranchCropVineBlock getSide() { return branch; }
            @Override protected Item getFruit() { return fruit; }
            @Override public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) { return seed.getDefaultInstance(); }
            @Override protected IntegerProperty getAgeProperty() { return GrapeCropBlock.AGE; }
            @Override public int getMaxAge() { return 9; }
            @Override protected int getBaseAge() { return 6; }
            @Override protected MapCodec<? extends BushBlock> codec() { return simpleCodec(Center::new); }
        }

        private final class Branch extends BranchCropVineBlock {
            Branch(Properties properties) { super(properties); }
            @Override protected CenterCropVineBlock getCenter() { return center; }
            @Override protected VineFruitBlock getHanging() { return hanging; }
            @Override protected Item getFruit() { return fruit; }
            @Override protected int getFruitChance() { return 5; }
            @Override public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) { return seed.getDefaultInstance(); }
            @Override protected IntegerProperty getAgeProperty() { return GrapeCropBlock.AGE; }
            @Override public int getMaxAge() { return 9; }
            @Override protected int getBaseAge() { return 6; }
            @Override protected MapCodec<? extends BushBlock> codec() { return simpleCodec(Branch::new); }
        }

        private final class HangingGrapes extends VineFruitBlock {
            HangingGrapes(Properties properties) { super(properties); }
            @Override protected Item getFruit(BlockState state) { return fruit; }
            @Override protected BranchCropVineBlock getHanger() { return branch; }
            @Override protected IntegerProperty getAgeProperty() { return FRUIT_AGE; }
            @Override public int getMaxAge() { return 9; }
            @Override protected int getBaseAge() { return 6; }
            @Override protected MapCodec<? extends Block> codec() { return simpleCodec(HangingGrapes::new); }
        }
    }

    private static final class WildGrape extends BushBlock {
        private final boolean hangsFromLeaves;

        WildGrape(Properties properties, boolean hangsFromLeaves) {
            super(properties);
            this.hangsFromLeaves = hangsFromLeaves;
        }

        @Override public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return hangsFromLeaves ? level.getBlockState(pos.above()).is(net.minecraft.tags.BlockTags.LEAVES)
                    : super.canSurvive(state, level, pos);
        }

        @Override protected MapCodec<? extends BushBlock> codec() {
            return simpleCodec(properties -> new WildGrape(properties, hangsFromLeaves));
        }
    }
}
