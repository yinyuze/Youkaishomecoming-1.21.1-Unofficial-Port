package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import vectorwing.farmersdelight.common.Configuration;

import java.util.List;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

final class TeaDrinks {
    private static final ResourceLocation COMFORT = ResourceLocation.parse("farmersdelight:comfort");

    static void register(List<Item> foods) {
        var sober = new MobEffectInstance(Coffee.SOBER, 1200);
        add(foods, "green_tea", false, effect(new MobEffectInstance(TeaEffects.POLYPHENOLS, 1200, 1)), effect(sober));
        add(foods, "white_tea", false, effect(sober), effect(new MobEffectInstance(TeaEffects.REFRESHING, 1200)));
        add(foods, "black_tea", false, effect(sober), effect(new MobEffectInstance(TeaEffects.THICK, 1200)));
        add(foods, "oolong_tea", false, effect(sober), effect(new MobEffectInstance(TeaEffects.MEDITATION, 1200)));
        add(foods, "dark_tea", false, effect(sober), effect(new MobEffectInstance(TeaEffects.SMOOTHING, 1200)));
        add(foods, "yellow_tea", false, effect(sober), effect(new MobEffectInstance(TeaEffects.BREATHING, 1200)));
        add(foods, "scarlet_tea", false, effect(new MobEffectInstance(TeaEffects.THICK, 1200)),
                effect(new MobEffectInstance(FleshFoods.YOUKAIFYING, 1200)));
        add(foods, "cornflower_tea", false, effect(new MobEffectInstance(MobEffects.REGENERATION, 200)));
        add(foods, "tea_mocha", true);
        add(foods, "saidi_tea", false, effect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1200)));
        add(foods, "sakura_honey_tea", false, effect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400)),
                effect(new MobEffectInstance(MobEffects.REGENERATION, 400)));
        add(foods, "genmai_tea", true, effect(new MobEffectInstance(TeaEffects.POLYPHENOLS, 1200)), effect(sober));
        add(foods, "green_water", false, new FoodProperties.PossibleEffect(new MobEffectInstance(TeaEffects.POLYPHENOLS, 600), 0.1F));
        add(foods, "red_grape_juice", 0xff9e2359, false);
        add(foods, "black_grape_juice", 0xff54263c, false);
        add(foods, "white_grape_juice", 0xffa7a772, false);
    }

    private static FoodProperties.PossibleEffect effect(MobEffectInstance effect) {
        return new FoodProperties.PossibleEffect(effect, 1);
    }

    private static void add(List<Item> foods, String name, boolean comfort, FoodProperties.PossibleEffect... effects) {
        add(foods, name, 0xffffffff, comfort, effects);
    }

    private static void add(List<Item> foods, String name, int color, boolean comfort, FoodProperties.PossibleEffect... effects) {
        var food = new FoodProperties.Builder().alwaysEdible().usingConvertsTo(Items.GLASS_BOTTLE);
        for (var effect : effects) food.effect(effect.effect(), effect.probability());
        var props = new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE).food(food.build());
        var item = Registry.register(BuiltInRegistries.ITEM, id(name), new TeaBottle(props, comfort));
        KitchenFluid.register(name, item, ResourceLocation.withDefaultNamespace("block/water_still"),
                ResourceLocation.withDefaultNamespace("block/water_flow"), color);
        foods.add(item);
    }

    static class TeaBottle extends Item {
        private final boolean comfort;

        TeaBottle(Properties properties, boolean comfort) {
            super(properties);
            this.comfort = comfort;
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.DRINK; }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            var stack = player.getItemInHand(hand);
            var food = stack.get(DataComponents.FOOD);
            if (food != null && Coffee.cannotTakeSoberingDrink(player)
                    && food.effects().stream().anyMatch(effect -> effect.effect().is(Coffee.SOBER))) {
                return InteractionResultHolder.fail(stack);
            }
            return super.use(level, player, hand);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
            if (comfort && !level.isClientSide) BuiltInRegistries.MOB_EFFECT.getHolder(COMFORT)
                    .ifPresent(effect -> eater.addEffect(new MobEffectInstance(effect, 1200)));
            return super.finishUsingItem(stack, level, eater);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            if (!Configuration.FOOD_EFFECT_TOOLTIP.get()) return;
            if (comfort) BuiltInRegistries.MOB_EFFECT.getHolder(COMFORT)
                    .ifPresent(effect -> Coffee.addEffectTooltip(new MobEffectInstance(effect, 1200), tooltip, context));
            var food = stack.get(DataComponents.FOOD);
            if (food == null) return;
            for (var effect : food.effects()) {
                var line = new java.util.ArrayList<Component>(1);
                Coffee.addEffectTooltip(effect.effect(), line, context);
                tooltip.add(effect.probability() == 1 ? line.getFirst()
                        : Component.translatable("youkaishomecoming.tooltip.chance", line.getFirst(), Math.round(effect.probability() * 100))
                        .withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        }
    }
}
