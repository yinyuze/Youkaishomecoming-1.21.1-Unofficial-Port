package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class MokaPot {
    public static final MokaBlock BLOCK = Registry.register(BuiltInRegistries.BLOCK, id("moka_pot"),
            new MokaBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.TERRACOTTA).sound(SoundType.METAL).noOcclusion()));
    public static final BlockItem ITEM = Registry.register(BuiltInRegistries.ITEM, id("moka_pot"),
            new MokaItem(new Item.Properties().stacksTo(1)));
    public static final Block KIT = Registry.register(BuiltInRegistries.BLOCK, id("moka_kit"),
            new MokaKitBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.TERRACOTTA).sound(SoundType.METAL).noOcclusion()));
    static final BlockItem KIT_ITEM = Registry.register(BuiltInRegistries.ITEM, id("moka_kit"),
            new BlockItem(KIT, new Item.Properties()));
    public static final BlockEntityType<MokaEntity> ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            id("moka_pot"), BlockEntityType.Builder.of(MokaEntity::new, BLOCK).build(null));
    public static final MenuType<MokaMenu> MENU = Registry.register(BuiltInRegistries.MENU, id("moka_pot"),
            new ExtendedScreenHandlerType<>(MokaMenu::new, BlockPos.STREAM_CODEC));
    public static final RecipeType<MokaRecipe> RECIPE = Registry.register(BuiltInRegistries.RECIPE_TYPE, id("moka_pot"),
            new RecipeType<>() {});
    static final DataComponentType<StoredStack> MEAL = component("moka_meal");
    static final DataComponentType<StoredStack> CONTAINER = component("moka_container");

    private MokaPot() {
    }

    static void register() {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id("moka_pot"), MokaRecipe.SERIALIZER);
        ItemStorage.SIDED.registerForBlockEntity(
                (pot, side) -> InventoryStorage.of(pot.inventory(), side == null ? Direction.DOWN : side), ENTITY);
    }

    private static DataComponentType<StoredStack> component(String path) {
        return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id(path),
                DataComponentType.<StoredStack>builder().persistent(ItemStack.STRICT_CODEC.xmap(StoredStack::new, StoredStack::item))
                        .networkSynchronized(ItemStack.STREAM_CODEC.map(StoredStack::new, StoredStack::item)).build());
    }

    private static final class MokaItem extends BlockItem {
        private MokaItem(Properties properties) {
            super(BLOCK, properties);
        }

        @Override
        public boolean isBarVisible(ItemStack stack) {
            return stack.has(MEAL);
        }

        @Override
        public int getBarWidth(ItemStack stack) {
            return Math.min(13, 1 + 12 * stack.getOrDefault(MEAL, StoredStack.EMPTY).item().getCount() / 64);
        }

        @Override
        public int getBarColor(ItemStack stack) {
            return 0x6666ff;
        }

        @Override
        public java.util.Optional<net.minecraft.world.inventory.tooltip.TooltipComponent> getTooltipImage(ItemStack stack) {
            var meal = stack.getOrDefault(MEAL, StoredStack.EMPTY).item();
            return java.util.Optional.of(new ServingTooltip(meal));
        }
    }

    public record ServingTooltip(ItemStack meal) implements net.minecraft.world.inventory.tooltip.TooltipComponent {}

    record StoredStack(ItemStack item) {
        static final StoredStack EMPTY = new StoredStack(ItemStack.EMPTY);

        @Override
        public boolean equals(Object other) {
            return other instanceof StoredStack stored && ItemStack.matches(item, stored.item);
        }

        @Override
        public int hashCode() {
            return 31 * ItemStack.hashItemAndComponents(item) + item.getCount();
        }
    }
}
