package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantItemStorage;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class CondimentFlasks {
    public static final long SERVING = FluidConstants.BUCKET / 20;
    private static final DataComponentType<Contents> CONTENTS = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
            id("flask_contents"), DataComponentType.<Contents>builder().persistent(Contents.CODEC).build());
    public static final Item EMPTY = Registry.register(BuiltInRegistries.ITEM, id("sake_bottle"),
            new EmptyFlask(new Item.Properties().stacksTo(1)));
    private static final Map<KitchenFluid, FlaskItem> FILLED = new LinkedHashMap<>();

    static void register(List<Item> foods, KitchenFluid... condiments) {
        FlaskVolumeIngredient.register();
        foods.add(EMPTY);
        FluidStorage.ITEM.registerForItems((stack, context) -> new FlaskStorage(context), EMPTY);
        for (var fluid : condiments) {
            registerBottle(foods, BuiltInRegistries.FLUID.getKey(fluid).getPath() + "_flask", fluid, false);
        }

        AttackBlockCallback.EVENT.register((player, level, hand, pos, face) -> {
            var state = level.getBlockState(pos);
            if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || !(state.getBlock() instanceof CondimentFlaskBlock block)) {
                return InteractionResult.PASS;
            }
            if (player.getCooldowns().isOnCooldown(block.asItem())) {
                return level.isClientSide ? InteractionResult.SUCCESS : InteractionResult.PASS;
            }
            if (!level.isClientSide) block.takeOne(state, level, pos, player);
            return InteractionResult.SUCCESS;
        });
    }

    static void registerWine(List<Item> foods, String path, KitchenFluid fluid) {
        registerBottle(foods, path, fluid, true);
    }

    private static void registerBottle(List<Item> foods, String path, KitchenFluid fluid, boolean wine) {
        var block = Registry.register(BuiltInRegistries.BLOCK, id(path), new CondimentFlaskBlock(
                BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS_PANE).pushReaction(PushReaction.DESTROY)));
        var item = Registry.register(BuiltInRegistries.ITEM, id(path), new FlaskItem(block, fluid, wine));
        FILLED.put(fluid, item);
        FluidStorage.ITEM.registerForItems((stack, context) -> new FlaskStorage(context), item);
        foods.add(item);
    }

    public static List<Block> blocks() {
        return FILLED.values().stream().map(BlockItem::getBlock).toList();
    }

    public static float model(ItemStack stack) {
        var fluid = contents(ItemVariant.of(stack)).fluid().getFluid();
        if (!(fluid instanceof KitchenFluid kitchen)) return 0;
        var item = FILLED.get(kitchen);
        if (item == null) return 0;
        var path = BuiltInRegistries.ITEM.getKey(item).getPath();
        return switch (path) {
            case "soy_sauce_flask" -> 1F / 14;
            case "mayonnaise_flask" -> 3F / 14;
            case "red_wine_bottle" -> 5F / 14;
            case "white_wine_bottle" -> 7F / 14;
            case "burgundy_bottle" -> 9F / 14;
            case "champagne_bottle" -> 11F / 14;
            case "van_allen_bottle" -> 13F / 14;
            default -> 0;
        };
    }

    public static Item displayItem(ItemStack stack) {
        var contents = contents(ItemVariant.of(stack));
        return contents.fluid().getFluid() instanceof KitchenFluid fluid && FILLED.containsKey(fluid)
                ? FILLED.get(fluid) : stack.getItem();
    }

    static ItemStack[] hintItems(KitchenFluid fluid) {
        var flask = FILLED.get(fluid);
        return flask == null ? new ItemStack[0] : new ItemStack[]{flask.getDefaultInstance()};
    }

    public static boolean isFlask(ItemStack stack) {
        return stack.is(EMPTY) || stack.getItem() instanceof FlaskItem;
    }

    static ItemStack sauce(ItemStack flask) {
        var contents = contents(ItemVariant.of(flask));
        return contents.amount() >= SERVING && contents.fluid().getFluid() instanceof KitchenFluid sauce
                && FILLED.containsKey(sauce) && !FILLED.get(sauce).wine
                ? sauce.drink().getDefaultInstance() : ItemStack.EMPTY;
    }

    static ItemStack useServing(ItemStack flask) {
        var content = contents(ItemVariant.of(flask));
        return updated(flask.copyWithCount(1), content.fluid(), content.amount() - SERVING);
    }

    static long amount(ItemStack flask) { return contents(ItemVariant.of(flask)).amount(); }

    static boolean containsServing(ItemStack stack, net.minecraft.world.level.material.Fluid fluid) {
        var contents = contents(ItemVariant.of(stack));
        return contents.amount() >= SERVING && contents.fluid().isOf(fluid);
    }

    private static Contents contents(ItemVariant variant) {
        var content = variant.getComponents().get(CONTENTS);
        if (content != null && content.isPresent()) return content.get();
        return variant.getItem() instanceof FlaskItem flask
                ? new Contents(FluidVariant.of(flask.fluid), FluidConstants.BUCKET) : Contents.EMPTY;
    }

    private static ItemStack updated(ItemStack stack, FluidVariant resource, long amount) {
        if (amount <= 0) return EMPTY.getDefaultInstance();
        if (amount == FluidConstants.BUCKET && resource.getFluid() instanceof KitchenFluid fluid) {
            var filled = FILLED.get(fluid);
            if (filled != null) return filled.getDefaultInstance();
        }
        stack.set(CONTENTS, new Contents(resource, amount));
        return stack;
    }

    private static void addAmount(List<Component> tooltip, Contents content) {
        long amount = content.amount();
        if (amount > 0 && amount < FluidConstants.BUCKET && amount % SERVING == 0) {
            tooltip.add(Component.translatable("youkaishomecoming.tooltip.flask_use", amount / SERVING, 20)
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    private static int barWidth(ItemStack stack) {
        return (int) (13 * contents(ItemVariant.of(stack)).amount() / FluidConstants.BUCKET);
    }

    private record Contents(FluidVariant fluid, long amount) {
        private static final Contents EMPTY = new Contents(FluidVariant.blank(), 0);
        private static final Codec<Contents> CODEC = RecordCodecBuilder.create(builder -> builder.group(
                FluidVariant.CODEC.fieldOf("fluid").forGetter(Contents::fluid),
                Codec.intRange(1, (int) FluidConstants.BUCKET).xmap(Integer::longValue, Long::intValue)
                        .fieldOf("amount").forGetter(Contents::amount)
        ).apply(builder, Contents::new));
    }

    private static final class FlaskStorage extends SingleVariantItemStorage<FluidVariant> {
        FlaskStorage(ContainerItemContext context) {
            super(context);
        }

        @Override protected boolean canInsert(FluidVariant fluid) {
            return fluid.getFluid() instanceof KitchenFluid kitchen && FILLED.containsKey(kitchen);
        }
        @Override protected FluidVariant getBlankResource() { return FluidVariant.blank(); }
        @Override protected FluidVariant getResource(ItemVariant variant) { return contents(variant).fluid(); }
        @Override protected long getAmount(ItemVariant variant) { return contents(variant).amount(); }
        @Override protected long getCapacity(FluidVariant variant) { return FluidConstants.BUCKET; }

        @Override
        protected ItemVariant getUpdatedVariant(ItemVariant variant, FluidVariant fluid, long amount) {
            return ItemVariant.of(updated(variant.toStack(), fluid, amount));
        }
    }

    private static final class EmptyFlask extends Item {
        EmptyFlask(Properties properties) { super(properties); }

        @Override
        public Component getName(ItemStack stack) {
            var content = contents(ItemVariant.of(stack));
            return content.fluid().isBlank() ? super.getName(stack)
                    : Component.translatable("youkaishomecoming.flask.of", FluidVariantAttributes.getName(content.fluid()));
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            var content = contents(ItemVariant.of(stack));
            if (!content.fluid().isBlank()) {
                tooltip.add(Component.translatable("youkaishomecoming.tooltip.flask_content",
                        FluidVariantAttributes.getName(content.fluid()).copy().withStyle(ChatFormatting.WHITE))
                        .withStyle(ChatFormatting.GRAY));
                addAmount(tooltip, content);
            }
            var wine = wineItem(content);
            if (wine == null) tooltip.add(Component.translatable("youkaishomecoming.tooltip.flask_info_sauce").withStyle(ChatFormatting.GRAY));
            else wine.addWineTooltips(context, tooltip);
        }

        @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.DRINK; }
        @Override public int getUseDuration(ItemStack stack, LivingEntity user) { return 10; }
        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            var stack = player.getItemInHand(hand);
            return wineItem(contents(ItemVariant.of(stack))) == null ? super.use(level, player, hand) : drink(player, hand);
        }
        @Override public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
            return drinkServing(stack, level, user);
        }
        @Override public boolean isBarVisible(ItemStack stack) { return stack.has(CONTENTS); }
        @Override public int getBarWidth(ItemStack stack) { return barWidth(stack); }
        @Override public int getBarColor(ItemStack stack) { return 0xffffff; }
    }

    private static final class FlaskItem extends BlockItem {
        private final KitchenFluid fluid;
        private final boolean wine;

        FlaskItem(Block block, KitchenFluid fluid, boolean wine) {
            super(block, new Item.Properties());
            this.fluid = fluid;
            this.wine = wine;
        }

        @Override
        public InteractionResult place(BlockPlaceContext context) {
            if ((context.getPlayer() != null && !context.getPlayer().isShiftKeyDown()) || context.getItemInHand().has(CONTENTS)) {
                return InteractionResult.PASS;
            }
            return super.place(context);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable("youkaishomecoming.tooltip.place").withStyle(ChatFormatting.GRAY));
            addAmount(tooltip, contents(ItemVariant.of(stack)));
            if (wine) addWineTooltips(context, tooltip);
        }

        @Override public UseAnim getUseAnimation(ItemStack stack) { return wine ? UseAnim.DRINK : UseAnim.NONE; }
        @Override public int getUseDuration(ItemStack stack, LivingEntity user) { return wine ? 10 : 0; }
        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return wine ? drink(player, hand) : super.use(level, player, hand);
        }
        @Override public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
            return wine ? drinkServing(stack, level, user) : stack;
        }
        @Override public boolean isBarVisible(ItemStack stack) { return stack.has(CONTENTS); }
        @Override public int getBarWidth(ItemStack stack) { return barWidth(stack); }
        @Override public int getBarColor(ItemStack stack) { return 0xffffff; }

        private void addWineTooltips(TooltipContext context, List<Component> tooltip) {
            if (!vectorwing.farmersdelight.common.Configuration.FOOD_EFFECT_TOOLTIP.get()) return;
            var food = fluid.drink().getDefaultInstance().get(DataComponents.FOOD);
            if (food == null) return;
            for (var effect : food.effects()) Coffee.addEffectTooltip(servingEffect(effect.effect()), tooltip, context);
        }
    }

    private static FlaskItem wineItem(Contents contents) {
        if (!(contents.fluid().getFluid() instanceof KitchenFluid fluid)) return null;
        var item = FILLED.get(fluid);
        return item != null && item.wine ? item : null;
    }

    private static InteractionResultHolder<ItemStack> drink(Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    private static ItemStack drinkServing(ItemStack stack, Level level, LivingEntity user) {
        var contents = contents(ItemVariant.of(stack));
        var wine = wineItem(contents);
        if (wine == null) return stack;
        var food = wine.fluid.drink().getDefaultInstance().get(DataComponents.FOOD);
        if (food != null && !level.isClientSide) {
            for (var effect : food.effects()) {
                if (level.random.nextFloat() < effect.probability()) user.addEffect(servingEffect(effect.effect()));
            }
        }
        if (stack.getCount() > 1) {
            var rest = stack.split(stack.getCount() - 1);
            if (user instanceof Player player) player.getInventory().placeItemBackInInventory(rest);
            else if (!level.isClientSide) user.spawnAtLocation(rest);
        }
        return updated(stack.copyWithCount(1), contents.fluid(), contents.amount() - SERVING);
    }

    private static MobEffectInstance servingEffect(MobEffectInstance effect) {
        int duration = effect.is(AlcoholDrinks.DRUNK) ? effect.getDuration() * (effect.getAmplifier() + 1) : effect.getDuration();
        return new MobEffectInstance(effect.getEffect(), duration / 5, effect.is(AlcoholDrinks.DRUNK) ? 0 : effect.getAmplifier());
    }
}
