package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SimpleCookingSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.List;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class Steamer {
    public static final Block POT = Registry.register(BuiltInRegistries.BLOCK, id("steamer_pot"),
            new SteamerBlock.Pot(properties(MapColor.METAL, SoundType.METAL, 2)));
    public static final Block RACK = Registry.register(BuiltInRegistries.BLOCK, id("steamer_rack"),
            new SteamerBlock.Rack(properties(MapColor.PLANT, SoundType.BAMBOO, 0.5F)));
    public static final Block LID = Registry.register(BuiltInRegistries.BLOCK, id("steamer_lid"),
            new SteamerBlock.Lid(properties(MapColor.WOOD, SoundType.WOOD, 0.5F)));
    public static final BlockEntityType<SteamerEntity> ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            id("steamer"), BlockEntityType.Builder.of(SteamerEntity::new, POT, RACK).build(null));
    static final RecipeType<SteamingRecipe> RECIPE = Registry.register(BuiltInRegistries.RECIPE_TYPE, id("steaming"),
            new RecipeType<>() {
                @Override
                public String toString() {
                    return id("steaming").toString();
                }
            });
    private static final RecipeSerializer<SteamingRecipe> SERIALIZER = Registry.register(
            BuiltInRegistries.RECIPE_SERIALIZER, id("steaming"), new SimpleCookingSerializer<>(SteamingRecipe::new, 200));
    static final SteamTrigger COOKED = Registry.register(BuiltInRegistries.TRIGGER_TYPES, id("steam"), new SteamTrigger());

    private Steamer() {
    }

    static List<Item> register() {
        ItemStorage.SIDED.registerForBlockEntity((rack, side) -> rack.columnStorage(), ENTITY);
        return List.of(item("steamer_pot", POT), item("steamer_rack", RACK), item("steamer_lid", LID));
    }

    private static BlockBehaviour.Properties properties(MapColor color, SoundType sound, float strength) {
        return BlockBehaviour.Properties.of().mapColor(color).sound(sound).strength(strength).forceSolidOn().noOcclusion();
    }

    private static Item item(String id, Block block) {
        return Registry.register(BuiltInRegistries.ITEM, id(id), new BlockItem(block, new Item.Properties()));
    }

    static final class SteamingRecipe extends AbstractCookingRecipe {
        private SteamingRecipe(String group, CookingBookCategory category, Ingredient ingredient,
                               ItemStack result, float experience, int time) {
            super(RECIPE, group, category, ingredient, result, experience, time);
        }

        @Override
        public ItemStack getToastSymbol() {
            return RACK.asItem().getDefaultInstance();
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return SERIALIZER;
        }

        @Override
        public boolean isSpecial() {
            return true;
        }
    }
}
