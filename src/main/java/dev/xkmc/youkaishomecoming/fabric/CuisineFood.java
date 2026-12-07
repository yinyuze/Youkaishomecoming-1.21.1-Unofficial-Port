package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Items;

import vectorwing.farmersdelight.common.Configuration;

import java.util.List;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

final class CuisineFood {
    static void register(List<Item> foods) {
        food(foods, "butter", 3, 0.3F, false);
        food(foods, "imitation_crab", 6, 1F, false);
        food(foods, "cucumber_slice", 1, 0.3F, true);
        food(foods, "tamagoyaki", 6, 0.6F, false);
        food(foods, "tamagoyaki_slice", 3, 0.6F, false);
        food(foods, "nattou", 4, 0.6F, false);
        food(foods, "nattou_gunkan", 7, 0.6F, true);
        food(foods, "seagrass_gunkan", 6, 0.6F, true);
        food(foods, "egg_nigiri", 7, 0.6F, true);
        roll(foods, "shinnko_maki", 6, 0.8F, 3);
        roll(foods, "kappa_maki", 6, 0.8F, 3);
        roll(foods, "egg_futomaki", 4, 0.8F, 6);
        roll(foods, "salmon_futomaki", 5, 1F, 6);
        roll(foods, "rainbow_futomaki", 6, 1F, 6);
        roll(foods, "california_roll", 5, 0.9F, 6);
        roll(foods, "tekka_maki", 7, 1F, 3, new FoodProperties.PossibleEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 400), 0.2F));
        roll(foods, "volcano_roll", 7, 1.2F, 6,
                new FoodProperties.PossibleEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 400), 0.6F),
                new FoodProperties.PossibleEffect(new MobEffectInstance(vectorwing.farmersdelight.common.registry.ModEffects.NOURISHMENT, 1200), 1));
        var nourish = vectorwing.farmersdelight.common.registry.ModEffects.NOURISHMENT;
        roll(foods, "roe_california_roll", 6, 1F, 6,
                new FoodProperties.PossibleEffect(new MobEffectInstance(CookedFoods.craby(), 600, 1), 1),
                new FoodProperties.PossibleEffect(new MobEffectInstance(nourish, 600), 1));
        roll(foods, "salmon_lover_roll", 7, 1.2F, 6,
                new FoodProperties.PossibleEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 400), 0.6F),
                new FoodProperties.PossibleEffect(new MobEffectInstance(nourish, 1200), 1));
        roll(foods, "rainbow_roll", 8, 1.2F, 6,
                new FoodProperties.PossibleEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 400), 0.35F),
                new FoodProperties.PossibleEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 400), 0.35F),
                new FoodProperties.PossibleEffect(new MobEffectInstance(nourish, 1200), 1));
        var soy = condiment(foods, "soy_sauce");
        var mayo = condiment(foods, "mayonnaise");
        CondimentFlasks.register(foods, soy, mayo);
        AlcoholDrinks.register(foods);
        BambooMeals.register(foods);
        FleshFoods.register(foods);
        RedVelvetCake.register(foods);
        CookedFoods.register(foods);
        IronCookware.registerMeals(foods);
        PlatedMeals.register(foods);
        FeastMeals.register(foods);
    }

    private static void roll(List<Item> foods, String path, int nutrition, float saturation, int slices,
                             FoodProperties.PossibleEffect... extraEffects) {
        int fullNutrition = nutrition * slices * 2 / 3;
        int combinedFoodValue = (int) (nutrition * slices * (1 + saturation * 2));
        var whole = new java.util.ArrayList<FoodProperties.PossibleEffect>();
        for (var effect : extraEffects) {
            float scaled = effect.probability() * slices;
            var instance = effect.effect();
            whole.add(scaled < 1 ? new FoodProperties.PossibleEffect(instance, scaled)
                    : new FoodProperties.PossibleEffect(new MobEffectInstance(instance.getEffect(),
                    (int) (instance.getDuration() * scaled), instance.getAmplifier()), 1));
        }
        if (combinedFoodValue > 40) whole.add(new FoodProperties.PossibleEffect(new MobEffectInstance(MobEffects.SATURATION, combinedFoodValue - 20), 1));
        food(foods, path, fullNutrition, saturation, false, whole.toArray(FoodProperties.PossibleEffect[]::new));
        food(foods, path + "_slice", nutrition, saturation, true, extraEffects);
    }

    private static KitchenFluid condiment(List<Item> foods, String name) {
        var bottle = Registry.register(BuiltInRegistries.ITEM, id(name + "_bottle"),
                new Item(new Item.Properties().craftRemainder(Items.GLASS_BOTTLE)));
        foods.add(bottle);
        String texture = "block/fluid/" + name;
        return KitchenFluid.register(name, bottle, id(texture + "_still"), id(texture + "_flow"), 0xffffffff);
    }

    private static void food(List<Item> tab, String name, int nutrition, float saturation, boolean fast, FoodProperties.PossibleEffect... effects) {
        var builder = new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation);
        if (fast) builder.fast();
        for (var effect : effects) builder.effect(effect.effect(), effect.probability());
        var properties = new Item.Properties().food(builder.build());
        var item = effects.length > 0 ? new FoodWithEffects(properties) : new Item(properties);
        tab.add(Registry.register(BuiltInRegistries.ITEM, id(name), item));
    }

    private static final class FoodWithEffects extends Item {
        private FoodWithEffects(Properties properties) {
            super(properties);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            addEffectTooltips(stack, tooltip);
        }
    }

    static void addEffectTooltips(ItemStack stack, List<Component> tooltip) {
        var food = stack.get(DataComponents.FOOD);
        if (food == null || !Configuration.FOOD_EFFECT_TOOLTIP.get()) return;
        for (var entry : food.effects()) {
            var effect = entry.effect();
            var text = Component.translatable(effect.getDescriptionId());
            if (effect.getAmplifier() > 0) {
                text = Component.translatable("potion.withAmplifier", text,
                        Component.translatable("potion.potency." + effect.getAmplifier()));
            }
            if (effect.getDuration() > 20) {
                text = Component.translatable("potion.withDuration", text, MobEffectUtil.formatDuration(effect, 1, 20));
            }
            text.withStyle(effect.getEffect().value().getCategory().getTooltipFormatting());
            tooltip.add(entry.probability() == 1 ? text : Component.translatable("youkaishomecoming.tooltip.chance", text,
                    Math.round(entry.probability() * 100)).withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    }
}
