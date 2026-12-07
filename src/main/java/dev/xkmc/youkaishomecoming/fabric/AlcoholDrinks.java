package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.List;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class AlcoholDrinks {
    public static final Holder<MobEffect> DRUNK = registerEffect("drunk", new DrinkEffect(MobEffectCategory.NEUTRAL, 0xf9e6cd)
            .addAttributeModifier(Attributes.ATTACK_DAMAGE, id("drunk"), 2, AttributeModifier.Operation.ADD_VALUE));
    static final Holder<MobEffect> EARTHY = registerEffect("earthy", new Earthy());
    private static final Holder<MobEffect> ENJOYABLE = registerEffect("enjoyable", new DrinkEffect(MobEffectCategory.NEUTRAL, 0xffffff));
    static final Holder<MobEffect> NATIVE_BLESSING = registerEffect("native_god_bless",
            new DrinkEffect(MobEffectCategory.BENEFICIAL, -5727850)
                    .addAttributeModifier(Attributes.ENTITY_INTERACTION_RANGE, id("native_god_bless"), 1, AttributeModifier.Operation.ADD_VALUE)
                    .addAttributeModifier(Attributes.BLOCK_INTERACTION_RANGE, id("native_god_bless"), 1, AttributeModifier.Operation.ADD_VALUE)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, id("native_god_bless"), 0.2F, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));

    private AlcoholDrinks() {}

    static void register(List<Item> foods) {
        add(foods, "mio", Items.GLASS_BOTTLE, 0xff7890e5, 1200, 0);
        add(foods, "mead", Items.GLASS_BOTTLE, 0xfffbe8a6, 1200, 0, effect(MobEffects.MOVEMENT_SPEED, 1200, 0));
        add(foods, "sparrow_sake", Items.BAMBOO, 0xfffffacd, 1200, 0, effect(MobEffects.LUCK, 1200, 0));
        add(foods, "kiku", Items.BOWL, 0xffd5d6b8, 1200, 0);
        add(foods, "hakutsuru", Items.BOWL, 0xfff1ddbd, 1200, 0);
        add(foods, "kappa_village", Items.BOWL, 0xffd5d6b8, 1200, 0,
                new FoodProperties.PossibleEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 1200), 0.5F));
        add(foods, "suigei", Items.BOWL, 0xffe3f9fb, 1200, 0, effect(MobEffects.WATER_BREATHING, 1200, 0));
        add(foods, "daiginjo", Items.BOWL, 0xffebc78b, 1200, 1, effect(MobEffects.DAMAGE_BOOST, 1200, 2));
        add(foods, "dassai", Items.BOWL, 0xffa86f64, 1200, 1, effect(MobEffects.DIG_SPEED, 1200, 2));
        add(foods, "tengu_tango", Items.BOWL, 0xffad6843, 1200, 1, effect(MobEffects.MOVEMENT_SPEED, 1200, 2));
        add(foods, "full_moons_eve", Items.BOWL, 0xfff3fafb, 1200, 0, effect(LunarGarden.PHANTOM, 1200, 1));
        add(foods, "scarlet_mist", Items.GLASS_BOTTLE, 0xffea6b88, 1200, 1, effect(DanmakuGraze.YOUKAIFIED, 1200, 0));
        add(foods, "wind_priestesses", Items.GLASS_BOTTLE, 0xff79e1ca, 1200, 0, effect(NATIVE_BLESSING, 600, 0));
        addWine(foods, "red_wine", 0xff932c39, 2000, effect(EARTHY, 1000, 0));
        addWine(foods, "white_wine", 0xffe6dbb9, 2000, effect(ENJOYABLE, 1000, 0));
        addWine(foods, "burgundy", 0xff7a1c2c, 3000, effect(EARTHY, 1500, 1));
        addWine(foods, "champagne", 0xffe2d7b1, 3000, effect(ENJOYABLE, 3000, 0));
        addWine(foods, "van_allen", 0xff991a5e, 3000, effect(EARTHY, 3000, 0));
    }

    private static Holder<MobEffect> registerEffect(String path, MobEffect effect) {
        return Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, id(path), effect);
    }

    private static FoodProperties.PossibleEffect effect(Holder<MobEffect> effect, int duration, int amplifier) {
        return new FoodProperties.PossibleEffect(new MobEffectInstance(effect, duration, amplifier), 1);
    }

    private static void addWine(List<Item> foods, String path, int color, int duration, FoodProperties.PossibleEffect effect) {
        var fluid = add(foods, path, Items.GLASS_BOTTLE, color, duration, 0, effect);
        CondimentFlasks.registerWine(foods, path + "_bottle", fluid);
    }

    private static KitchenFluid add(List<Item> foods, String path, Item container, int color, int duration, int amplifier,
                                    FoodProperties.PossibleEffect... effects) {
        var food = new FoodProperties.Builder().alwaysEdible().usingConvertsTo(container)
                .effect(new MobEffectInstance(DRUNK, duration, amplifier), 1);
        for (var effect : effects) food.effect(effect.effect(), effect.probability());
        var item = Registry.register(BuiltInRegistries.ITEM, id(path),
                new AlcoholItem(new Item.Properties().food(food.build()).craftRemainder(container).stacksTo(16)));
        foods.add(item);
        return KitchenFluid.register(path, item, container, ResourceLocation.withDefaultNamespace("block/water_still"),
                ResourceLocation.withDefaultNamespace("block/water_flow"), color);
    }

    private static final class AlcoholItem extends TeaDrinks.TeaBottle {
        AlcoholItem(Properties properties) { super(properties, false); }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            var drunk = player.getEffect(DRUNK);
            if (CoffeeEffects.isSober(player) || drunk != null && drunk.getAmplifier() >= 4) {
                return InteractionResultHolder.fail(player.getItemInHand(hand));
            }
            return super.use(level, player, hand);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
            var drunk = eater.getEffect(DRUNK);
            var food = stack.get(DataComponents.FOOD);
            if (!level.isClientSide && drunk != null && food != null) {
                for (var effect : food.effects()) {
                    var added = effect.effect();
                    if (added.is(DRUNK)) {
                        int amplifier = Math.min(4, drunk.getAmplifier() + added.getAmplifier() + 1);
                        eater.addEffect(new MobEffectInstance(DRUNK, drunk.getDuration() + added.getDuration(), amplifier));
                    }
                }
            }
            return super.finishUsingItem(stack, level, eater);
        }
    }

    private static class DrinkEffect extends MobEffect {
        DrinkEffect(MobEffectCategory category, int color) { super(category, color); }
    }

    private static final class Earthy extends DrinkEffect {
        Earthy() { super(MobEffectCategory.BENEFICIAL, 0x8b6914); }

        @Override public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            return duration % Math.max(1, 10 / (amplifier + 1)) == 0;
        }

        @Override public boolean applyEffectTick(LivingEntity entity, int amplifier) {
            if (entity instanceof Player player && player.getFoodData().getFoodLevel() > 18
                    && player.getHealth() < player.getMaxHealth()) {
                player.heal(1);
                player.getFoodData().addExhaustion(4);
            }
            return true;
        }
    }
}
