package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.fabricmc.fabric.api.registry.FabricBrewingRecipeRegistryBuilder;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;
import java.util.Properties;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class LunarGarden {
    private static final Block MANDRAKE = block("mandrake", new HerbCrop(Block.Properties.ofFullCopy(Blocks.WHEAT), false));
    private static final Block UDUMBARA = block("udumbara", new HerbCrop(Block.Properties.ofFullCopy(Blocks.WHEAT).lightLevel(s -> 2), true));
    private static final Block WILD_MANDRAKE = block("wild_mandrake", new WildHerb(Block.Properties.ofFullCopy(Blocks.DANDELION)));
    private static final Block WILD_UDUMBARA = block("wild_udumbara", new WildHerb(Block.Properties.ofFullCopy(Blocks.DANDELION).lightLevel(s -> 2)));
    static final Block LANTERN = block("moon_lantern", new MoonLantern(Block.Properties.ofFullCopy(Blocks.LANTERN)));
    private static final Item ROOT = item("mandrake_root", new ItemNameBlockItem(MANDRAKE, new Item.Properties()));
    private static final Item FLOWER = item("mandrake_flower", new Item(new Item.Properties()));
    private static final Item DRIED = item("dried_mandrake_flower", new Item(new Item.Properties()));
    private static final Item STRIPPED = item("stripped_mandrake_root", new Item(new Item.Properties()));
    private static final Item COOKED = item("cooked_mandrake_root", new Item(new Item.Properties()
            .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6F).build())));
    private static final Item LEAVES = item("udumbara_seeds", new ItemNameBlockItem(UDUMBARA, new Item.Properties()));
    private static final Item BLOOM = item("udumbara_flower", new Item(new Item.Properties()));
    static final Holder<MobEffect> PHANTOM = effect("phantom", new MoonEffect());
    private static final Holder<MobEffect> APHRODISIAC = effect("aphrodisiac", new BreedingEffect());
    private static final PlayerActionTrigger LEAF_PICKED = Registry.register(BuiltInRegistries.TRIGGER_TYPES,
            id("udumbara_leaves"), new PlayerActionTrigger());
    private static int bloomDuration = 200;
    private static int healingPeriod = 60;
    private static int damageReduction = 4;

    private LunarGarden() {}

    static void register(List<Item> crops) {
        var wildMandrake = item("wild_mandrake", new BlockItem(WILD_MANDRAKE, new Item.Properties()));
        var wildUdumbara = item("wild_udumbara", new BlockItem(WILD_UDUMBARA, new Item.Properties()));
        item("moon_lantern", new BlockItem(LANTERN, new Item.Properties()) {
            @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
                tooltip.add(Component.translatable("youkaishomecoming.tooltip.moon_lantern_place").withStyle(ChatFormatting.GRAY));
                tooltip.add(Component.translatable("youkaishomecoming.tooltip.moon_lantern_hold").withStyle(ChatFormatting.GRAY));
            }
        });
        crops.addAll(List.of(ROOT, FLOWER, wildMandrake, DRIED, STRIPPED, COOKED, LEAVES, BLOOM, wildUdumbara));
        var compost = CompostingChanceRegistry.INSTANCE;
        compost.add(ROOT, 0.3F);
        compost.add(LEAVES, 0.3F);
        compost.add(FLOWER, 0.5F);
        compost.add(BLOOM, 0.5F);
        compost.add(wildMandrake, 0.65F);
        compost.add(wildUdumbara, 0.65F);
        HomecomingFood.addWildCropFeature("mandrake");
        HomecomingFood.addWildCropFeature("udumbara");
        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            if (!source.isBuiltin() || !key.location().getNamespace().equals("minecraft")) return;
            String path = key.location().getPath();
            if (!path.equals("chests/ancient_city") && !path.equals("chests/ancient_city_ice_box")) return;
            table.withPool(net.minecraft.world.level.storage.loot.LootPool.lootPool()
                    .add(net.minecraft.world.level.storage.loot.entries.LootItem.lootTableItem(LEAVES)
                            .when(net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition.randomChance(0.3F))
                            .apply(net.minecraft.world.level.storage.loot.functions.SetItemCountFunction.setCount(
                                    net.minecraft.world.level.storage.loot.providers.number.UniformGenerator.between(2, 4)))));
        });
        var potion = Registry.registerForHolder(BuiltInRegistries.POTION, id("aphrodisiac"),
                new Potion(new MobEffectInstance(APHRODISIAC, 3600)));
        var extended = Registry.registerForHolder(BuiltInRegistries.POTION, id("long_aphrodisiac"),
                new Potion(new MobEffectInstance(APHRODISIAC, 9600)));
        FabricBrewingRecipeRegistryBuilder.BUILD.register(registry -> {
            registry.registerPotionRecipe(Potions.HEALING, Ingredient.of(DRIED), potion);
            registry.registerPotionRecipe(potion, Ingredient.of(Items.REDSTONE), extended);
        });
    }

    static List<Block> blocks() { return List.of(MANDRAKE, UDUMBARA, WILD_MANDRAKE, WILD_UDUMBARA, LANTERN); }

    static void configure(Properties properties) {
        bloomDuration = (int) HomecomingConfig.number(properties, "udumbaraDuration", 200, 0, 100000, true);
        healingPeriod = (int) HomecomingConfig.number(properties, "udumbaraHealingPeriod", 60, 0, 10000, true);
        damageReduction = (int) HomecomingConfig.number(properties, "udumbaraFullMoonReduction", 4, 0, 100, true);
    }

    static int fullMoonReduction(LivingEntity entity) {
        var effect = entity.getEffect(PHANTOM);
        var level = entity.level();
        if (effect == null || !level.isNight()) return 0;
        return holdsLantern(entity) || level.canSeeSky(entity.blockPosition().above()) && level.getMoonBrightness() > 0.8F
                ? damageReduction << Math.min(effect.getAmplifier(), 20) : 0;
    }

    public static boolean dampensVibration(Entity source) {
        if (source instanceof TraceableEntity traceable && traceable.getOwner() instanceof LivingEntity owner) source = owner;
        return source instanceof LivingEntity entity && entity.hasEffect(PHANTOM);
    }

    private static boolean holdsLantern(LivingEntity entity) {
        return entity.getMainHandItem().is(LANTERN.asItem()) || entity.getOffhandItem().is(LANTERN.asItem());
    }

    private static Block block(String path, Block block) { return Registry.register(BuiltInRegistries.BLOCK, id(path), block); }
    private static Item item(String path, Item item) { return Registry.register(BuiltInRegistries.ITEM, id(path), item); }
    private static Holder<MobEffect> effect(String path, MobEffect effect) {
        return Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, id(path), effect);
    }

    private static final class HerbCrop extends CropBlock {
        private static final VoxelShape SHORT = box(0, 0, 0, 16, 6, 16);
        private static final VoxelShape MEDIUM = box(0, 0, 0, 16, 8, 16);
        private static final VoxelShape TALL = box(0, 0, 0, 16, 12, 16);
        private final boolean lunar;

        HerbCrop(Properties properties, boolean lunar) { super(properties); this.lunar = lunar; }
        @Override public MapCodec<? extends CropBlock> codec() { return simpleCodec(properties -> new HerbCrop(properties, lunar)); }
        @Override protected ItemLike getBaseSeedId() { return lunar ? LEAVES : ROOT; }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return switch (getAge(state)) { case 0 -> SHORT; case 1 -> MEDIUM; case 7 -> Shapes.block(); default -> TALL; };
        }
        @Override public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return lunar ? mayPlaceOn(level.getBlockState(pos.below()), level, pos.below()) : super.canSurvive(state, level, pos);
        }
        @Override protected boolean isRandomlyTicking(BlockState state) { return lunar || super.isRandomlyTicking(state); }
        @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
            return !lunar && super.isValidBonemealTarget(level, pos, state);
        }
        @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (!lunar) {
                super.randomTick(state, level, pos, random);
                return;
            }
            int age = getAge(state);
            if (level.isNight() && age < getMaxAge()) {
                boolean underLantern = false;
                for (var check : BlockPos.betweenClosed(pos.offset(-1, 1, -1), pos.offset(1, 3, 1))) {
                    if (level.getBlockState(check).is(LANTERN)) {
                        underLantern = true;
                        break;
                    }
                }
                boolean canBloom = underLantern || level.getMoonBrightness() > 0.8F;
                if ((underLantern || level.canSeeSky(pos)) && (age < getMaxAge() - 1 || canBloom)
                        && random.nextInt((int) (25F / getGrowthSpeed(this, level, pos)) + 1) == 0) {
                    level.setBlock(pos, getStateForAge(age + 1), Block.UPDATE_CLIENTS);
                    if (age + 1 == getMaxAge()) level.scheduleTick(pos, this, bloomDuration);
                }
            } else if (level.isDay() && age > 0 && level.canSeeSky(pos)) {
                level.setBlock(pos, getStateForAge(age - 1), Block.UPDATE_CLIENTS);
            }
        }
        @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (lunar && isMaxAge(state)) level.setBlock(pos, getStateForAge(getMaxAge() - 1), Block.UPDATE_CLIENTS);
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            int age = getAge(state);
            if (!lunar || age < getMaxAge() - 1) return InteractionResult.PASS;
            if (!level.isClientSide) {
                boolean leaf = age == getMaxAge() - 1;
                popResource(level, pos, (leaf ? LEAVES : BLOOM).getDefaultInstance());
                level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1, 0.8F + level.random.nextFloat() * 0.4F);
                var next = getStateForAge(leaf ? 2 : age - 1);
                level.setBlock(pos, next, Block.UPDATE_CLIENTS);
                level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, next));
                if (leaf && player instanceof ServerPlayer server) LEAF_PICKED.award(server);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    private static final class WildHerb extends BushBlock {
        WildHerb(Properties properties) { super(properties); }
        @Override protected MapCodec<? extends BushBlock> codec() { return simpleCodec(WildHerb::new); }
    }

    private static final class MoonLantern extends LanternBlock {
        private static final VoxelShape SHAPE = Shapes.or(box(5, 0, 5, 11, 2, 11), box(4, 2, 4, 12, 7, 12),
                box(3, 7, 3, 13, 13, 13), box(6, 13, 6, 10, 16, 10));
        MoonLantern(Properties properties) { super(properties); }
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return SHAPE; }
    }

    private static final class MoonEffect extends MobEffect {
        MoonEffect() { super(MobEffectCategory.BENEFICIAL, 0xfbdcfD); }
        @Override public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) { return true; }
        @Override public boolean applyEffectTick(LivingEntity entity, int amplifier) {
            var level = entity.level();
            if (entity.getY() < level.getMinBuildHeight()) {
                entity.teleportTo(entity.getX(), level.getMaxBuildHeight(), entity.getZ());
                entity.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 6000));
            }
            if (healingPeriod > 0 && entity.tickCount % healingPeriod == 0 && level.isNight()
                    && (level.canSeeSky(entity.blockPosition().above()) || holdsLantern(entity))) entity.heal(1 << Math.min(amplifier, 20));
            return true;
        }
    }

    private static final class BreedingEffect extends MobEffect {
        BreedingEffect() { super(MobEffectCategory.NEUTRAL, 0xe17a84); }
        @Override public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) { return true; }
        @Override public boolean applyEffectTick(LivingEntity entity, int amplifier) {
            if (entity instanceof Animal animal && animal.getAge() == 0 && animal.getInLoveTime() < 20) {
                animal.setInLoveTime(60);
                animal.level().broadcastEntityEvent(animal, EntityEvent.IN_LOVE_HEARTS);
            }
            return true;
        }
    }
}
