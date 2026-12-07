package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

import java.util.Locale;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class CuisineBoard {
    public static final net.minecraft.world.level.block.Block BLOCK = Registry.register(BuiltInRegistries.BLOCK, id("cuisine_board"),
            new CuisineBoardBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS)
                    .strength(1).noOcclusion().pushReaction(PushReaction.DESTROY)));
    public static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, id("cuisine_board"),
            new BlockItem(BLOCK, new Item.Properties()));
    public static final Item EMPTY_HAND_ICON = Registry.register(BuiltInRegistries.ITEM, id("empty_hand_icon"),
            new Item(new Item.Properties()));
    public static final BlockEntityType<CuisineBoardEntity> ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            id("cuisine_board"), BlockEntityType.Builder.of(CuisineBoardEntity::new, BLOCK).build(null));
    public static final RecipeType<CuisineRecipe> RECIPE = Registry.register(BuiltInRegistries.RECIPE_TYPE, id("cuisine"),
            new RecipeType<>() {});
    static final PlayerActionTrigger COMPLETED = Registry.register(BuiltInRegistries.TRIGGER_TYPES, id("table"), new PlayerActionTrigger());

    static void register() {
        for (var kind : CuisineRecipe.Kind.values()) {
            Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id("cuisine_" + kind.name().toLowerCase(Locale.ROOT)),
                    kind.serializer());
        }
    }
}
