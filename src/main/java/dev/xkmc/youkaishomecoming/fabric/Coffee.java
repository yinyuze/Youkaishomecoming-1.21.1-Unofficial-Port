package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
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
import java.util.Locale;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

final class Coffee {
    private static final ResourceLocation SOBER_ID = id("sober");
    private static final ResourceLocation DRUNK_ID = id("drunk");
    private static final ResourceLocation COMFORT = ResourceLocation.parse("farmersdelight:comfort");
    static final Holder<MobEffect> SOBER = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, SOBER_ID, new Sober());
    static final Holder<MobEffect> CAFFEINATED = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,
            id("caffeinated"), new Caffeinated());

    static void register(List<Item> foods) {
        EntitySleepEvents.ALLOW_SLEEPING.register((player, pos) -> CoffeeEffects.isSober(player) ? Player.BedSleepingProblem.OTHER_PROBLEM : null);
        for (var coffee : Drink.values()) {
            String name = coffee.name().toLowerCase(Locale.ROOT);
            foods.add(Registry.register(BuiltInRegistries.ITEM, id(name), new CoffeeItem(coffee)));
        }
        foods.add(Registry.register(BuiltInRegistries.ITEM, id("bowl_of_cream"), new Item(new Item.Properties().craftRemainder(Items.BOWL))));
    }

    static boolean cannotTakeSoberingDrink(Player player) {
        return CoffeeEffects.isSober(player) || BuiltInRegistries.MOB_EFFECT.getHolder(DRUNK_ID).filter(player::hasEffect).isPresent();
    }

    private enum Drink {
        ESPRESSO(2, 0, false), AMERICANO(1, 0, false), RISTRETTO(3, 0, false),
        LATTE(1, 4, false), AFFOGATO(1, 2, true), CON_PANNA(2, 2, true),
        CAPPUCCINO(1, 5, true), MACCHIATO(1, 5, true), MOCHA(1, 6, true);

        private final int strength;
        private final int nutrition;
        private final boolean creamy;

        Drink(int strength, int nutrition, boolean creamy) {
            this.strength = strength;
            this.nutrition = nutrition;
            this.creamy = creamy;
        }

        private Item.Properties properties() {
            var food = new FoodProperties.Builder().nutrition(nutrition).saturationModifier(0.6F).alwaysEdible()
                    .usingConvertsTo(Items.GLASS_BOTTLE)
                    .effect(new MobEffectInstance(CAFFEINATED, 1200, strength - 1), 1)
                    .effect(new MobEffectInstance(SOBER, strength * 1200), 1);
            if (nutrition >= strength) food.fast();
            return new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE).food(food.build());
        }
    }

    private static final class CoffeeItem extends Item {
        private final boolean creamy;

        CoffeeItem(Drink drink) {
            super(drink.properties());
            creamy = drink.creamy;
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            return UseAnim.DRINK;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            if (cannotTakeSoberingDrink(player)) {
                return InteractionResultHolder.fail(player.getItemInHand(hand));
            }
            return super.use(level, player, hand);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
            if (creamy && !level.isClientSide) BuiltInRegistries.MOB_EFFECT.getHolder(COMFORT)
                    .ifPresent(effect -> eater.addEffect(new MobEffectInstance(effect, 3600)));
            return super.finishUsingItem(stack, level, eater);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            if (!Configuration.FOOD_EFFECT_TOOLTIP.get()) return;
            if (creamy) BuiltInRegistries.MOB_EFFECT.getHolder(COMFORT)
                    .ifPresent(effect -> addEffectTooltip(new MobEffectInstance(effect, 3600), tooltip, context));
            var food = stack.get(DataComponents.FOOD);
            if (food != null) for (var effect : food.effects()) addEffectTooltip(effect.effect(), tooltip, context);
        }

    }

    static void addEffectTooltip(MobEffectInstance effect, List<Component> tooltip, Item.TooltipContext context) {
            var text = Component.translatable(effect.getDescriptionId());
            if (effect.getAmplifier() > 0) {
                text = Component.translatable("potion.withAmplifier", text, Component.translatable("potion.potency." + effect.getAmplifier()));
            }
            tooltip.add(Component.translatable("potion.withDuration", text, MobEffectUtil.formatDuration(effect, 1, context.tickRate()))
                    .withStyle(effect.getEffect().value().getCategory().getTooltipFormatting()));
    }

    private static final class Caffeinated extends MobEffect {
        private Caffeinated() {
            super(MobEffectCategory.BENEFICIAL, -10667225);
            addAttributeModifier(Attributes.ATTACK_DAMAGE, id("caffeinated"), 0.1F, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        }
    }

    private static final class Sober extends MobEffect {
        private Sober() {
            super(MobEffectCategory.NEUTRAL, 0x21c189);
        }

    }
}
