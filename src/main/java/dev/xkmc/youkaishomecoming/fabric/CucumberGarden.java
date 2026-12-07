package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.List;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

final class CucumberGarden {
    static final Block CROP = Registry.register(BuiltInRegistries.BLOCK, id("cucumber"),
            new CucumberCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT).noOcclusion()));
    static final Block WILD = Registry.register(BuiltInRegistries.BLOCK, id("wild_cucumber"),
            new WildCucumber(BlockBehaviour.Properties.ofFullCopy(Blocks.DANDELION)));
    static final Item SEEDS = Registry.register(BuiltInRegistries.ITEM, id("cucumber_seeds"),
            new ItemNameBlockItem(CROP, new Item.Properties()));
    static final Item FRUIT = Registry.register(BuiltInRegistries.ITEM, id("cucumber"),
            new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).build())));
    static final PlayerActionTrigger TOP_HARVEST = Registry.register(BuiltInRegistries.TRIGGER_TYPES, id("cucumber"),
            new PlayerActionTrigger());

    static void register(List<Item> crops) {
        var wild = Registry.register(BuiltInRegistries.ITEM, id("wild_cucumber"), new BlockItem(WILD, new Item.Properties()));
        var compost = CompostingChanceRegistry.INSTANCE;
        compost.add(SEEDS, 0.3F);
        compost.add(FRUIT, 0.5F);
        compost.add(wild, 0.65F);
        crops.addAll(List.of(SEEDS, FRUIT, wild));
    }

    private static final class WildCucumber extends BushBlock {
        private static final MapCodec<WildCucumber> CODEC = simpleCodec(WildCucumber::new);

        WildCucumber(Properties properties) { super(properties); }
        @Override protected MapCodec<? extends BushBlock> codec() { return CODEC; }
    }
}

