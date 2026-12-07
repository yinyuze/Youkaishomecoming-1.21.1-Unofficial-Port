package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SimpleCookingSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.GenerationStep;

import java.util.List;
import vectorwing.farmersdelight.common.Configuration;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class HomecomingFood {
    static final BeanCropBlock SOYBEAN = registerBlock("soybean", new BeanCropBlock(copy(Blocks.WHEAT), false));
    static final BeanCropBlock REDBEAN = registerBlock("redbean", new BeanCropBlock(copy(Blocks.WHEAT), true));
    private static final Block WILD_SOYBEAN = registerBlock("wild_soybean", new WildBean(copy(Blocks.DANDELION)));
    private static final Block WILD_REDBEAN = registerBlock("wild_redbean", new WildBean(copy(Blocks.DANDELION)));

    private static final Item SOYBEAN_SEED = seed("soybean", SOYBEAN);
    private static final Item REDBEAN_SEED = seed("redbean", REDBEAN);
    private static final Item PODS = registerItem("pods", new Item(new Item.Properties()));
    private static final Item PODS_BAG = blockItem("pods_bag", registerBlock("pods_bag", new Block(copy(Blocks.BROWN_WOOL))));
    private static final Item SOYBEAN_BAG = blockItem("soybean_bag", registerBlock("soybean_bag", new Block(copy(Blocks.BROWN_WOOL))));
    private static final Item REDBEAN_BAG = blockItem("redbean_bag", registerBlock("redbean_bag", new Block(copy(Blocks.BROWN_WOOL))));
    private static final Item ICE_CUBE = registerItem("ice_cube", new Item(new Item.Properties()));
    private static final Item MILK_POPSICLE = popsicle("milk_popsicle", 4, 0.3F);
    private static final Item BIG_POPSICLE = popsicle("big_popsicle", 2, 0.1F);
    public static final Block DRYING_RACK = registerBlock("drying_rack", new DryingRackBlock(copy(Blocks.BAMBOO_PLANKS).noOcclusion()));
    private static final Item DRYING_RACK_ITEM = blockItem("drying_rack", DRYING_RACK);
    public static final BlockEntityType<DryingRackEntity> DRYING_RACK_ENTITY = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE, id("drying_rack"),
            BlockEntityType.Builder.of(DryingRackEntity::new, DRYING_RACK).build(null));
    static final RecipeType<DryingRecipe> DRYING_RECIPE = Registry.register(
            BuiltInRegistries.RECIPE_TYPE, id("drying_rack"), new RecipeType<>() {
                @Override
                public String toString() {
                    return id("drying_rack").toString();
                }
            });
    static final RecipeSerializer<DryingRecipe> DRYING_SERIALIZER = Registry.register(
            BuiltInRegistries.RECIPE_SERIALIZER, id("drying_rack"), new SimpleCookingSerializer<>(DryingRecipe::new, 100));
    private static final Block COFFEA = registerBlock("coffea", new CoffeaCropBlock(copy(Blocks.WHEAT)));
    private static final Block WILD_COFFEA = registerBlock("wild_coffea", new DoublePlantBlock(copy(Blocks.DANDELION)));
    static final Item GREEN_COFFEE_BEAN = seed("green_coffee_bean", COFFEA);
    static final Item COFFEE_BERRIES = registerItem("coffee_berries", new Item(new Item.Properties()));
    private static final Item COFFEE_BEANS = registerItem("coffee_beans", new Item(new Item.Properties()));
    private static final Item COFFEE_POWDER = registerItem("coffee_powder", new Item(new Item.Properties()));
    private static final Item COFFEE_BEAN_BAG = blockItem("coffee_bean_bag",
            registerBlock("coffee_bean_bag", new Block(copy(Blocks.BROWN_WOOL))));
    private static final Item SHAVED_ICE = registerItem("shaved_ice_over_rice", new ShavedIceItem());
    private static final TagKey<Item> DOUGH = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:foods/dough"));
    private static final Item MANTOU = registerItem("mantou", new Item(new Item.Properties()
            .food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.6F).build())));

    private HomecomingFood() {
    }

    static void register() {
        Item wildSoybean = blockItem("wild_soybean", WILD_SOYBEAN);
        Item wildRedbean = blockItem("wild_redbean", WILD_REDBEAN);
        Item wildCoffea = blockItem("wild_coffea", WILD_COFFEA);

        var composting = CompostingChanceRegistry.INSTANCE;
        composting.add(SOYBEAN_SEED, 0.3F);
        composting.add(REDBEAN_SEED, 0.3F);
        composting.add(PODS, 0.5F);
        composting.add(wildSoybean, 0.65F);
        composting.add(wildRedbean, 0.65F);
        composting.add(GREEN_COFFEE_BEAN, 0.3F);
        composting.add(COFFEE_BERRIES, 0.5F);
        composting.add(wildCoffea, 0.65F);
        addWildCropFeature("soybean");
        addWildCropFeature("redbean");
        addWildCropFeature("coffea");
        ItemStorage.SIDED.registerForBlockEntity((rack, direction) -> direction == Direction.DOWN ? null : rack.input(),
                DRYING_RACK_ENTITY);

        var crops = new java.util.ArrayList<>(List.of(SOYBEAN_SEED, PODS, REDBEAN_SEED,
                wildSoybean, wildRedbean, PODS_BAG, SOYBEAN_BAG, REDBEAN_BAG, GREEN_COFFEE_BEAN, COFFEE_BERRIES,
                wildCoffea, COFFEE_BEANS, COFFEE_POWDER, COFFEE_BEAN_BAG));
        TeaGarden.register(crops);
        addWildCropFeature("tea");
        CucumberGarden.register(crops);
        addWildCropFeature("cucumber");
        GrapeGarden.register(crops);
        LunarGarden.register(crops);
        addTab("crop", SOYBEAN_SEED, crops);
        var foods = new java.util.ArrayList<>(List.of(ICE_CUBE, MILK_POPSICLE, BIG_POPSICLE, SHAVED_ICE, MANTOU));
        Coffee.register(foods);
        TeaDrinks.register(foods);
        CuisineFood.register(foods);
        CharacterContent.addFairyFoods(foods);
        registerFilledBreads(foods);
        addTab("food", MILK_POPSICLE, foods);
        var eggs = List.of("lamprey", "tuna", "boar", "crab", "deer", "rumia", "cirno", "hakurei_reimu", "mystia_lorelei", "sunny_milk", "luna_child", "star_sapphire", "yukari_yakumo",
                "kochiya_sanae", "komeiji_koishi", "remilia_scarlet", "kirisame_marisa").stream()
                .map(name -> BuiltInRegistries.ITEM.get(id(name + "_spawn_egg"))).toList();
        addTab("youkais_homecoming", eggs.getFirst(), eggs);
        var utensils = new java.util.ArrayList<>(Steamer.register());
        MokaPot.register();
        Kettle.register();
        CuisineBoard.register();
        FermentationTank.register();
        WoodBasin.register();
        utensils.addFirst(MokaPot.ITEM);
        utensils.add(Kettle.ITEM);
        utensils.add(CuisineBoard.ITEM);
        utensils.add(FermentationTank.ITEM);
        utensils.add(WoodBasin.ITEM);
        utensils.add(WineShelf.ITEM);
        utensils.add(LunarGarden.LANTERN.asItem());
        IronCookware.register(utensils);
        KitchenRacks.register(utensils);
        utensils.add(MokaPot.KIT_ITEM);
        utensils.addFirst(DRYING_RACK_ITEM);
        ProduceBaskets.register(utensils);
        DiningFurniture.register(utensils);
        ShrineBlocks.register(utensils);
        addTab("block", DRYING_RACK_ITEM, utensils);
    }

    public static List<Block> plants() {
        var plants = new java.util.ArrayList<>(List.of(SOYBEAN, REDBEAN, WILD_SOYBEAN, WILD_REDBEAN, COFFEA, WILD_COFFEA,
                TeaGarden.TEA, TeaGarden.WILD_TEA, CucumberGarden.CROP, CucumberGarden.WILD));
        plants.addAll(GrapeGarden.blocks());
        plants.addAll(LunarGarden.blocks());
        return plants;
    }

    private static void registerFilledBreads(List<Item> foods) {
        for (String type : List.of("bun", "oyaki")) {
            foods.add(registerItem("raw_" + type, new Item(new Item.Properties())));
            boolean bun = type.equals("bun");
            var food = new FoodProperties.Builder().nutrition(bun ? 8 : 6).saturationModifier(bun ? 0.8F : 0.6F);
            foods.add(registerItem(type, new Item(new Item.Properties().food(food.build()))));
        }
    }

    static void addWildCropFeature(String crop) {
        BiomeModifications.addFeature(
                BiomeSelectors.tag(TagKey.create(Registries.BIOME, id("spawns/" + crop))),
                GenerationStep.Decoration.VEGETAL_DECORATION,
                ResourceKey.create(Registries.PLACED_FEATURE, id(crop)));
    }

    private static void addTab(String key, Item icon, List<Item> items) {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id(key), FabricItemGroup.builder()
                .title(Component.translatable("itemGroup.youkaishomecoming." + key))
                .icon(icon::getDefaultInstance)
                .displayItems((parameters, output) -> items.stream()
                        .filter(item -> item != MANTOU || parameters.holders().lookupOrThrow(Registries.ITEM)
                                .get(DOUGH).filter(tag -> tag.size() > 0).isPresent())
                        .forEach(output::accept))
                .build());
    }

    private static BlockBehaviour.Properties copy(Block source) {
        return BlockBehaviour.Properties.ofFullCopy(source);
    }

    private static <T extends Block> T registerBlock(String path, T block) {
        return Registry.register(BuiltInRegistries.BLOCK, id(path), block);
    }

    private static Item registerItem(String path, Item item) {
        return Registry.register(BuiltInRegistries.ITEM, id(path), item);
    }

    private static Item blockItem(String path, Block block) {
        return registerItem(path, new BlockItem(block, new Item.Properties()));
    }

    private static Item seed(String path, Block crop) {
        return registerItem(path, new ItemNameBlockItem(crop, new Item.Properties()));
    }

    private static Item popsicle(String path, int nutrition, float saturation) {
        var food = new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation)
                .fast().usingConvertsTo(Items.STICK).build();
        return registerItem(path, new Item(new Item.Properties().food(food).craftRemainder(Items.STICK).stacksTo(16)));
    }

    private static final class ShavedIceItem extends Item {
        private static final ResourceLocation NOURISHMENT = ResourceLocation.parse("farmersdelight:nourishment");
        private static final int NOURISHMENT_DURATION = 2400;

        private ShavedIceItem() {
            super(new Item.Properties().craftRemainder(Items.GLASS_BOTTLE).stacksTo(16)
                    .food(new FoodProperties.Builder().nutrition(10).saturationModifier(0.8F).alwaysEdible()
                            .usingConvertsTo(Items.GLASS_BOTTLE).build()));
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
            var result = super.finishUsingItem(stack, level, eater);
            if (!level.isClientSide) {
                BuiltInRegistries.MOB_EFFECT.getHolder(NOURISHMENT)
                        .ifPresent(effect -> eater.addEffect(new MobEffectInstance(effect, NOURISHMENT_DURATION)));
            }
            return result;
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return UseAnim.DRINK;
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            if (!Configuration.FOOD_EFFECT_TOOLTIP.get()) return;
            BuiltInRegistries.MOB_EFFECT.getHolder(NOURISHMENT).ifPresent(effect -> {
                var instance = new MobEffectInstance(effect, NOURISHMENT_DURATION);
                tooltip.add(Component.translatable("potion.withDuration", Component.translatable(instance.getDescriptionId()),
                        MobEffectUtil.formatDuration(instance, 1, context.tickRate()))
                        .withStyle(effect.value().getCategory().getTooltipFormatting()));
            });
        }
    }

    private static final class WildBean extends BushBlock {
        private static final MapCodec<WildBean> CODEC = simpleCodec(WildBean::new);

        private WildBean(Properties properties) {
            super(properties);
        }

        @Override
        protected MapCodec<? extends BushBlock> codec() {
            return CODEC;
        }
    }
}
