package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class FermentationTank {
    public static final Block BLOCK = Registry.register(BuiltInRegistries.BLOCK, id("fermentation_tank"),
            new FermentationTankBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).noOcclusion()));
    public static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, id("fermentation_tank"),
            new BlockItem(BLOCK, new Item.Properties()));
    public static final BlockEntityType<FermentationTankEntity> ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            id("fermentation_tank"), BlockEntityType.Builder.of(FermentationTankEntity::new, BLOCK).build(null));
    static final RecipeType<FermentationRecipe> RECIPE = Registry.register(BuiltInRegistries.RECIPE_TYPE, id("fermentation"),
            new RecipeType<>() {});

    static void register() {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id("simple_fermentation"), FermentationRecipe.SERIALIZER);
        FluidStorage.SIDED.registerForBlockEntity((tank, side) -> tank.tank(), ENTITY);
        ItemStorage.SIDED.registerForBlockEntity((tank, side) -> InventoryStorage.of(tank.inventory(), null), ENTITY);
    }
}
