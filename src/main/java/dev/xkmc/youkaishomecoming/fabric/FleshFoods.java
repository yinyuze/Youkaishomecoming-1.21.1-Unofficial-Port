package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Properties;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class FleshFoods {
    static final TagKey<Item> KNIVES = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:tools/knife"));
    private static final TagKey<EntityType<?>> SOURCES = TagKey.create(Registries.ENTITY_TYPE, id("flesh_source"));
    private static final TagKey<Item> FLESH_FOOD = TagKey.create(Registries.ITEM, id("flesh_food"));
    public static final Holder<MobEffect> YOUKAIFYING = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,
            id("youkaifying"), new Transformation());
    private static int time = 1200;
    private static int threshold = 6000;
    private static int duration = 24000;
    private static int chance = 20;
    private static int confusion = 200;
    private static int prolongation = 6000;

    private FleshFoods() {}

    static void register(List<Item> foods) {
        var flesh = add(foods, "flesh", 2, 0.3F, false);
        var cooked = add(foods, "cooked_flesh", 5, 0.8F, false);
        add(foods, "flesh_slice", 1, 0.3F, true);
        add(foods, "cooked_flesh_slice", 2, 0.8F, true);
        add(foods, "flesh_roll", 3, 0.8F, true,
                new MobEffectInstance(vectorwing.farmersdelight.common.registry.ModEffects.NOURISHMENT, 3600));
        var blood = Registry.register(BuiltInRegistries.ITEM, id("blood_bottle"),
                new Item(new Item.Properties().craftRemainder(Items.GLASS_BOTTLE)) {
                    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
                        tooltip.add(ItemDescriptions.text("obtain").append(
                                ItemDescriptions.transformationText("item.obtain_blood")));
                    }
                });
        foods.add(blood);
        KitchenFluid.register("blood", blood, id("block/fluid/blood_still"), id("block/fluid/blood_flow"), -1);
        ServerLivingEntityEvents.AFTER_DEATH.register((target, source) -> {
            if (!(source.getEntity() instanceof LivingEntity attacker)) return;
            boolean hairband = RumiaHairbandItem.isWornBy(attacker);
            if (hairband) RumiaHairbandItem.dropHead(target);
            if (!target.getType().is(SOURCES)) return;
            boolean knife = attacker.getMainHandItem().is(KNIVES)
                    && (attacker.hasEffect(YOUKAIFYING) || attacker.hasEffect(DanmakuGraze.YOUKAIFIED));
            if (knife) target.spawnAtLocation((target.isOnFire() ? cooked : flesh).getDefaultInstance());
            if (hairband) target.spawnAtLocation((target.isOnFire() ? cooked : flesh).getDefaultInstance());
            if (!knife && !hairband) return;
            var hand = attacker.getOffhandItem();
            if (!hand.is(Items.GLASS_BOTTLE)) return;
            hand.shrink(1);
            if (attacker instanceof Player player) player.getInventory().placeItemBackInInventory(blood.getDefaultInstance());
            else attacker.spawnAtLocation(blood.getDefaultInstance());
        });
    }

    static void configure(Properties properties) {
        time = (int) HomecomingConfig.number(properties, "youkaifyingTime", 1200, 0, 100000, true);
        threshold = (int) HomecomingConfig.number(properties, "youkaifyingThreshold", 6000, 0, 1000000, true);
        duration = (int) HomecomingConfig.number(properties, "youkaifiedDuration", 24000, 0, 1000000, true);
        chance = (int) HomecomingConfig.number(properties, "youkaifyingChance", 20, 0, 100, true);
        confusion = (int) HomecomingConfig.number(properties, "youkaifyingConfusionTime", 200, 0, 100000, true);
        prolongation = (int) HomecomingConfig.number(properties, "youkaifiedProlongation", 6000, 0, 100000, true);
    }

    static Item add(List<Item> foods, String name, int nutrition, float saturation, boolean fast, MobEffectInstance... effects) {
        return add(foods, name, nutrition, saturation, fast, null, effects);
    }

    static Item add(List<Item> foods, String name, int nutrition, float saturation, boolean fast, Item container, MobEffectInstance... effects) {
        var food = new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation);
        if (fast) food.fast();
        var properties = new Item.Properties();
        if (container != null) {
            food.usingConvertsTo(container);
            properties.stacksTo(16).craftRemainder(container);
        }
        for (var effect : effects) food.effect(effect, 1);
        boolean rawFlesh = name.equals("flesh");
        var item = Registry.register(BuiltInRegistries.ITEM, id(name), new Item(properties.food(food.build())) {
            @Override public Component getName(ItemStack stack) {
                return fleshName(getDescriptionId(stack));
            }

            @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
                CuisineFood.addEffectTooltips(stack, tooltip);
                ItemDescriptions.addFleshTaste(tooltip);
                if (rawFlesh) {
                    var detail = ItemDescriptions.canSeeDetails(ItemDescriptions.viewer())
                            ? ItemDescriptions.transformationText("item.obtain_flesh")
                            : ItemDescriptions.text("item.unknown");
                    tooltip.add(ItemDescriptions.source(detail));
                }
            }

            @Override public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
                ItemStack result = entity.eat(level, stack, foodFor(stack, entity));
                if (!level.isClientSide && entity instanceof Player player) advance(player);
                return result;
            }
        });
        foods.add(item);
        return item;
    }

    static net.minecraft.network.chat.MutableComponent fleshName(String key) {
        var player = ItemDescriptions.viewer();
        boolean revealed = player != null && player.hasEffect(DanmakuGraze.YOUKAIFIED);
        return Component.translatable(key, Component.translatable(revealed
                ? "youkaishomecoming.flesh.flesh_youkai" : "youkaishomecoming.flesh.flesh_human"));
    }

    public static boolean isFlesh(ItemStack item) { return item.is(FLESH_FOOD); }

    static FoodProperties foodFor(ItemStack stack, LivingEntity entity) {
        var food = stack.get(DataComponents.FOOD);
        int factor = entity.hasEffect(DanmakuGraze.YOUKAIFIED) ? 3 : entity.hasEffect(YOUKAIFYING) ? 2 : 1;
        if (food == null || factor == 1) return food;
        return new FoodProperties(food.nutrition() * factor, food.saturation() * factor, food.canAlwaysEat(),
                food.eatSeconds(), food.usingConvertsTo(), food.effects());
    }

    static void advance(Player player) {
        if (player.hasEffect(DanmakuGraze.FAIRY) || CoffeeEffects.isSober(player)) return;
        var transformed = player.getEffect(DanmakuGraze.YOUKAIFIED);
        if (transformed != null) {
            player.addEffect(new MobEffectInstance(DanmakuGraze.YOUKAIFIED, transformed.getDuration() + prolongation,
                    0, true, false, true));
            return;
        }
        var growing = player.getEffect(YOUKAIFYING);
        if (growing != null) {
            int remaining = growing.getDuration() + time;
            if (remaining > threshold) {
                player.removeEffect(YOUKAIFYING);
                player.addEffect(new MobEffectInstance(DanmakuGraze.YOUKAIFIED, duration, 0, true, false, true));
            } else player.addEffect(new MobEffectInstance(YOUKAIFYING, remaining, 0, false, false, false));
        } else if (player.getRandom().nextDouble() < chance / 100.0) {
            player.addEffect(new MobEffectInstance(YOUKAIFYING, time, 0, false, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, confusion, 0, false, false, true));
        }
    }

    public static boolean blocksTransformation(LivingEntity entity, MobEffectInstance effect) {
        if (effect.is(YOUKAIFYING)) return entity.hasEffect(DanmakuGraze.FAIRY) || entity.hasEffect(DanmakuGraze.YOUKAIFIED);
        if (effect.is(DanmakuGraze.YOUKAIFIED)) return entity.hasEffect(DanmakuGraze.FAIRY);
        return effect.is(DanmakuGraze.FAIRY) && (entity.hasEffect(YOUKAIFYING) || entity.hasEffect(DanmakuGraze.YOUKAIFIED));
    }

    private static final class Transformation extends MobEffect {
        Transformation() { super(MobEffectCategory.NEUTRAL, 0xc86432); }
    }
}
