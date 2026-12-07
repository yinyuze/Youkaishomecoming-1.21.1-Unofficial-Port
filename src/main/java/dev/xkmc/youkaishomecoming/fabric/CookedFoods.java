package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import vectorwing.farmersdelight.common.registry.ModEffects;
import vectorwing.farmersdelight.common.block.PieBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

import java.util.List;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

final class CookedFoods {
    private static final net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> CRABY = Registry.registerForHolder(
            BuiltInRegistries.MOB_EFFECT, id("craby"), new Craby());

    static void register(List<Item> foods) {
        LampreyFishing.register(foods);
        TunaFishing.register(foods);
        dev.xkmc.youkaishomecoming.fabric.crab.CrabFishing.register(foods);
        dev.xkmc.youkaishomecoming.fabric.animals.GameAnimals.register();
        for (String base : List.of("venison", "boarchop")) {
            String cut = base.equals("venison") ? "_slice" : "_bits";
            add(foods, "raw_" + base, 4, 0.3F, false, null);
            add(foods, "grilled_" + base, 10, 0.8F, false, null);
            add(foods, "raw_" + base + cut, 2, 0.3F, true, null);
            add(foods, "grilled_" + base + cut, 6, 0.8F, true, null);
        }
        add(foods, "honey_glazed_cucumber", 10, 0.8F, false, Items.BOWL,
                new MobEffectInstance(ModEffects.NOURISHMENT, 3600), new MobEffectInstance(ModEffects.COMFORT, 3600));
        var dolphinsGrace = MobEffects.DOLPHINS_GRACE;
        addWithChance(foods, "raw_tuna", 9, 0.3F, false, dolphinsGrace, 800, 0.3F);
        addWithChance(foods, "raw_tuna_slice", 4, 0.3F, true, dolphinsGrace, 400, 0.3F);
        addWithChance(foods, "seared_tuna", 12, 0.8F, false, dolphinsGrace, 800, 0.4F);
        addWithChance(foods, "seared_tuna_slice", 5, 0.8F, true, dolphinsGrace, 400, 0.4F);
        addWithChance(foods, "otoro", 9, 0.3F, false, dolphinsGrace, 800, 0.5F);
        addNigiri(foods, "tuna_nigiri", 7, 0.8F, 400, 0.3F, 1200);
        addNigiri(foods, "otoro_nigiri", 10, 1F, 600, 0.5F, 2400);
        addWithChance(foods, "crab", 2, 0.3F, false, CRABY, 600, 0.2F);
        addWithChance(foods, "steamed_crab", 6, 0.8F, false, CRABY, 600, 0.3F);
        addWithChance(foods, "crab_meat", 6, 0.8F, false, CRABY, 600, 0.5F);
        registerFood(foods, "crab_roe", new FoodProperties.Builder().nutrition(6).saturationModifier(0.8F)
                .effect(new MobEffectInstance(CRABY, 600, 1), 0.5F), new Item.Properties());
        add(foods, "tofu_crab_stew", 12, 0.8F, false, Items.BOWL, new MobEffectInstance(CRABY, 3600),
                new MobEffectInstance(ModEffects.NOURISHMENT, 3600), new MobEffectInstance(ModEffects.COMFORT, 3600));
        var nightVision = MobEffects.NIGHT_VISION;
        addWithChance(foods, "raw_lamprey", 2, 0.3F, false, nightVision, 2400, 0.5F);
        addWithChance(foods, "raw_lamprey_fillet", 1, 0.3F, true, nightVision, 1800, 0.5F);
        addWithChance(foods, "roasted_lamprey", 10, 0.8F, false, nightVision, 2400, 1F);
        addWithChance(foods, "roasted_lamprey_fillet", 6, 0.8F, true, nightVision, 1800, 1F);
        add(foods, "kabayaki", 8, 0.8F, true, null, new MobEffectInstance(nightVision, 2400),
                new MobEffectInstance(ModEffects.NOURISHMENT, 2400));
        add(foods, "lamprey_skewer", 14, 0.8F, true, Items.STICK, new MobEffectInstance(nightVision, 4800),
                new MobEffectInstance(ModEffects.NOURISHMENT, 4800), new MobEffectInstance(ModEffects.COMFORT, 4800));
        for (String name : List.of("grilled_eel_over_rice", "shirayuki", "han_palace")) {
            add(foods, name, 12, 0.8F, false, Items.BOWL, new MobEffectInstance(nightVision, 3600),
                    new MobEffectInstance(ModEffects.NOURISHMENT, 3600), new MobEffectInstance(ModEffects.COMFORT, 3600));
        }
        add(foods, "lorelei_nigiri", 7, 0.8F, true, null, new MobEffectInstance(nightVision, 1800),
                new MobEffectInstance(ModEffects.NOURISHMENT, 1800));
        add(foods, "tofu", 4, 0.5F, false, null);
        add(foods, "oily_bean_curd", 4, 0.8F, false, null);
        add(foods, "onigili", 6, 0.6F, false, null);
        add(foods, "senbei", 4, 0.6F, false, null);
        add(foods, "sekibankiyaki", 6, 0.6F, false, null);
        add(foods, "yakumo_inari", 6, 0.6F, false, null);
        add(foods, "pork_rice_ball", 8, 0.6F, false, null);
        add(foods, "steamed_egg_in_bamboo", 6, 0.6F, false, null);
        add(foods, "doughnut", 6, 0.6F, false, null);
        add(foods, "higi_chocolate", 4, 0.8F, false, null, new MobEffectInstance(HigiEffect.EFFECT, 1200));
        add(foods, "higi_doughnut", 10, 0.8F, false, null, new MobEffectInstance(HigiEffect.EFFECT, 1200),
                new MobEffectInstance(ModEffects.NOURISHMENT, 600));
        add(foods, "candy_apple", 4, 0.3F, true, Items.STICK);
        add(foods, "apaki", 12, 0.8F, false, Items.BOWL, new MobEffectInstance(ModEffects.NOURISHMENT, 3600));
        add(foods, "avgolemono", 8, 0.6F, false, Items.BOWL,
                new MobEffectInstance(ModEffects.COMFORT, 3600), new MobEffectInstance(MobEffects.GLOWING, 3600));
        add(foods, "tuscan_salmon", 12, 0.8F, false, Items.BOWL,
                new MobEffectInstance(ModEffects.NOURISHMENT, 3600), new MobEffectInstance(ModEffects.COMFORT, 3600));
        add(foods, "blazing_red_curry", 10, 0.8F, false, Items.BOWL,
                new MobEffectInstance(ModEffects.NOURISHMENT, 3600), new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 3600));
        add(foods, "lions_head", 12, 0.8F, false, Items.BOWL, new MobEffectInstance(ModEffects.NOURISHMENT, 3600),
                new MobEffectInstance(ModEffects.COMFORT, 3600), new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 3600));
        add(foods, "longevity_noodles", 12, 0.8F, false, Items.BOWL,
                new MobEffectInstance(ModEffects.NOURISHMENT, 3600), new MobEffectInstance(ModEffects.COMFORT, 3600));
        add(foods, "sweet_ormosia_mochi_mixed_boiled", 8, 0.8F, false, Items.BOWL,
                new MobEffectInstance(ModEffects.COMFORT, 3600));
        UnconsciousEffect.register();
        add(foods, "koishi_mousse", 8, 0.6F, false, null, new MobEffectInstance(UnconsciousEffect.EFFECT, 400));
        add(foods, "mapo_tofu", 12, 0.8F, false, Items.BOWL,
                new MobEffectInstance(ModEffects.NOURISHMENT, 3600),
                new MobEffectInstance(ModEffects.COMFORT, 3600),
                new MobEffectInstance(MobEffects.DAMAGE_BOOST, 3600));
        add(foods, "mochi", 4, 0.6F, true, null);
        add(foods, "tsukimi_dango", 3, 0.6F, true, null);
        add(foods, "sakura_mochi", 4, 0.6F, true, null);
        add(foods, "yashouma_dango", 6, 0.6F, true, null);
        add(foods, "coffee_mochi", 4, 0.6F, true, null,
                new MobEffectInstance(Coffee.CAFFEINATED, 1200), new MobEffectInstance(Coffee.SOBER, 1200));
        add(foods, "matcha_mochi", 4, 0.6F, true, null, new MobEffectInstance(TeaEffects.POLYPHENOLS, 1200));
        add(foods, "kinako_dango", 12, 0.6F, true, Items.STICK, new MobEffectInstance(ModEffects.NOURISHMENT, 1200));
        add(foods, "mitarashi_dango", 12, 0.6F, true, Items.STICK, new MobEffectInstance(ModEffects.NOURISHMENT, 2400));
        add(foods, "assorted_dango", 12, 0.6F, true, Items.STICK, new MobEffectInstance(ModEffects.NOURISHMENT, 2400));
        add(foods, "udumbara_cake", 8, 0.6F, false, Items.BOWL,
                new MobEffectInstance(ModEffects.NOURISHMENT, 3600), new MobEffectInstance(LunarGarden.PHANTOM, 3600));
        registerFood(foods, "roe", new FoodProperties.Builder().nutrition(1).saturationModifier(0.6F)
                .effect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 400), 0.3F), new Item.Properties());
        registerFood(foods, "tobiko_gunkan", new FoodProperties.Builder().nutrition(8).saturationModifier(0.8F).fast()
                .effect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 400), 0.3F)
                .effect(new MobEffectInstance(ModEffects.NOURISHMENT, 2400), 1), new Item.Properties());
        var slice = Registry.register(BuiltInRegistries.ITEM, id("tarte_lune_slice"), new Item(new Item.Properties()
                .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6F).build())));
        var pie = Registry.register(BuiltInRegistries.BLOCK, id("tarte_lune"), new PieBlock(Block.Properties.of()
                .mapColor(MapColor.COLOR_PURPLE).forceSolidOn().strength(0.5F)
                .sound(SoundType.WOOL).pushReaction(PushReaction.DESTROY), () -> slice));
        foods.add(Registry.register(BuiltInRegistries.ITEM, id("tarte_lune"), new BlockItem(pie, new Item.Properties())));
        foods.add(slice);
    }

    static net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> craby() { return CRABY; }

    private static final class Craby extends net.minecraft.world.effect.MobEffect {
        Craby() { super(net.minecraft.world.effect.MobEffectCategory.BENEFICIAL, 0xffffff); }
    }

    private static void addWithChance(List<Item> foods, String name, int nutrition, float saturation, boolean fast,
                                      net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int duration, float chance) {
        var food = new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation)
                .effect(new MobEffectInstance(effect, duration), chance);
        if (fast) food.fast();
        registerFood(foods, name, food, new Item.Properties());
    }

    private static void addNigiri(List<Item> foods, String path, int nutrition, float saturation, int dolphinTime,
                                  float chance, int nourishmentTime) {
        registerFood(foods, path, new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).fast()
                .effect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, dolphinTime), chance)
                .effect(new MobEffectInstance(ModEffects.NOURISHMENT, nourishmentTime), 1), new Item.Properties());
    }

    static void add(List<Item> foods, String name, int nutrition, float saturation, boolean fast,
                            Item container, MobEffectInstance... effects) {
        var food = new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation);
        var properties = new Item.Properties();
        if (fast) food.fast();
        if (container != null) {
            food.usingConvertsTo(container);
            properties.stacksTo(16).craftRemainder(container);
        }
        for (var effect : effects) food.effect(effect, 1);
        registerFood(foods, name, food, properties);
    }

    private static void registerFood(List<Item> foods, String name, FoodProperties.Builder food, Item.Properties properties) {
        foods.add(Registry.register(BuiltInRegistries.ITEM, id(name), new Item(properties.food(food.build())) {
            @Override
            public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
                CuisineFood.addEffectTooltips(stack, tooltip);
            }
        }));
    }
}
