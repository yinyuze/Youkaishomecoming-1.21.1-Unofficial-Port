package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.FrogVariant;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.TooltipFlag;

import java.util.Map;
import java.util.List;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class CharacterContent {
    static final PlayerActionTrigger TRADED_DANMAKU = PlayerActionTrigger.register("trade_danmaku");
    public static final Item KOISHI_HAT = Registry.register(BuiltInRegistries.ITEM, id("koishi_hat"),
            new KoishiHatItem(new Item.Properties().rarity(Rarity.EPIC)));
    public static final Item CIRNO_WINGS = Registry.register(BuiltInRegistries.ITEM, id("cirno_wings"),
            new CirnoWingsItem(new Item.Properties().rarity(Rarity.EPIC)));
    public static final EntityType<RumiaEntity> RUMIA = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("rumia"),
            EntityType.Builder.of(RumiaEntity::new, MobCategory.MONSTER).sized(0.4F, 1.7F)
                    .clientTrackingRange(10).build(id("rumia").toString()));
    public static final Item RUMIA_HAIRBAND = Registry.register(BuiltInRegistries.ITEM, id("rumia_hairband"),
            new RumiaHairbandItem(new Item.Properties().rarity(Rarity.EPIC)));

    public static final EntityType<ReimuEntity> REIMU = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("hakurei_reimu"),
            EntityType.Builder.of(ReimuEntity::new, MobCategory.MONSTER).sized(0.4F, 1.8F)
                    .clientTrackingRange(10).build(id("hakurei_reimu").toString()));
    public static final EntityType<CirnoEntity> CIRNO = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("cirno"),
            EntityType.Builder.of(CirnoEntity::new, MobCategory.MONSTER).sized(0.4F, 1.8F)
                    .clientTrackingRange(10).build(id("cirno").toString()));
    public static final EntityType<FairyIce> FAIRY_ICE_PROJECTILE = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("fairy_ice_crystal"),
            EntityType.Builder.<FairyIce>of(FairyIce::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(4)
                    .updateInterval(10).noSave().build(id("fairy_ice_crystal").toString()));
    public static final EntityType<FrozenFrog> FROZEN_FROG_PROJECTILE = Registry.register(BuiltInRegistries.ENTITY_TYPE, id("frozen_frog"),
            EntityType.Builder.<FrozenFrog>of(FrozenFrog::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(4)
                    .updateInterval(10).noSave().build(id("frozen_frog").toString()));
    public static final Map<String, Item> FROZEN_FROGS = Map.of("cold", frog("cold"), "warm", frog("warm"), "temperate", frog("temperate"));
    public static final Item FAIRY_ICE = Registry.register(BuiltInRegistries.ITEM, id("fairy_ice_crystal"), new FairyIceItem(new Item.Properties()));
    public static final Item FAIRY_CANDY = Registry.register(BuiltInRegistries.ITEM, id("fairy_candy"),
            new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.6F).fast()
                    .effect(new MobEffectInstance(DanmakuGraze.FAIRY, 1200), 1).build())) {
                @Override public void appendHoverText(ItemStack stack, TooltipContext context,
                                                       List<Component> tooltip, TooltipFlag flag) {
                    CuisineFood.addEffectTooltips(stack, tooltip);
                }
            });
    public static final Item CIRNO_HAIRBAND = Registry.register(BuiltInRegistries.ITEM, id("cirno_hairband"),
            new CirnoHairbandItem(new Item.Properties().rarity(Rarity.EPIC)));

    public static final EntityType<FairyAndMystiaEntity> SUNNY = fairy("sunny_milk", FairyAndMystiaEntity.Character.SUNNY, 0xB14435, 0xFCF5D8);
    public static final EntityType<FairyAndMystiaEntity> LUNA = fairy("luna_child", FairyAndMystiaEntity.Character.LUNA, 0xFFF9DA, 0xA26B4F);
    public static final EntityType<FairyAndMystiaEntity> STAR = fairy("star_sapphire", FairyAndMystiaEntity.Character.STAR, 0x353D95, 0x482E25);
    public static final EntityType<FairyAndMystiaEntity> MYSTIA = fairy("mystia_lorelei", FairyAndMystiaEntity.Character.MYSTIA, 0x9B6D79, 0xF4BDAE);

    public static final EntityType<YoukaiBossEntity> YUKARI = boss("yukari_yakumo", bossFactory(YoukaiBossEntity.Character.YUKARI), 0x4B1442, 0xFFFFFF);
    public static final EntityType<YoukaiBossEntity> SANAE = boss("kochiya_sanae", bossFactory(YoukaiBossEntity.Character.SANAE), 0x4EAFF9, 0xFFFFFF);
    public static final EntityType<YoukaiBossEntity> KOISHI = boss("komeiji_koishi", bossFactory(YoukaiBossEntity.Character.KOISHI), 0x88BA7F, 0x645856);
    public static final EntityType<YoukaiBossEntity> REMILIA = boss("remilia_scarlet", bossFactory(YoukaiBossEntity.Character.REMILIA), 0xF3C1CC, 0x86B9F3);
    public static final EntityType<MarisaEntity> MARISA = boss("kirisame_marisa", MarisaEntity::new, 0x52403C, 0xFAF2EF);

    private CharacterContent() {}

    private static EntityType.EntityFactory<YoukaiBossEntity> bossFactory(YoukaiBossEntity.Character character) {
        return (type, level) -> new YoukaiBossEntity(type, level, character);
    }

    private static <T extends YoukaiBossEntity> EntityType<T> boss(String name, EntityType.EntityFactory<T> factory,
                                                                 int background, int spots) {
        var type = Registry.register(BuiltInRegistries.ENTITY_TYPE, id(name),
                EntityType.Builder.of(factory, MobCategory.MONSTER)
                        .sized(0.4F, 1.8F).clientTrackingRange(10).build(id(name).toString()));
        FabricDefaultAttributeRegistry.register(type, YoukaiBossEntity.attributes());
        Registry.register(BuiltInRegistries.ITEM, id(name + "_spawn_egg"), new SpawnEggItem(type, background, spots, new Item.Properties()));
        return type;
    }

    private static EntityType<FairyAndMystiaEntity> fairy(String name, FairyAndMystiaEntity.Character character, int background, int spots) {
        var type = Registry.register(BuiltInRegistries.ENTITY_TYPE, id(name),
                EntityType.Builder.<FairyAndMystiaEntity>of((entity, level) -> new FairyAndMystiaEntity(entity, level, character), MobCategory.MONSTER)
                        .sized(0.4F, 1.8F).clientTrackingRange(10).build(id(name).toString()));
        FabricDefaultAttributeRegistry.register(type, FairyAndMystiaEntity.attributes(character));
        Registry.register(BuiltInRegistries.ITEM, id(name + "_spawn_egg"),
                new SpawnEggItem(type, background, spots, new Item.Properties()));
        return type;
    }

    private static Item frog(String variant) {
        ResourceKey<FrogVariant> key = ResourceKey.create(Registries.FROG_VARIANT, ResourceLocation.withDefaultNamespace(variant));
        return Registry.register(BuiltInRegistries.ITEM, id("frozen_frog_" + variant), new FrozenFrogItem(new Item.Properties(), key));
    }

    static void addFairyFoods(List<Item> foods) {
        foods.add(FAIRY_CANDY);
        foods.add(FAIRY_ICE);
        for (String variant : List.of("temperate", "cold", "warm")) foods.add(FROZEN_FROGS.get(variant));
    }

    private static void registerFoodConversions() {
        UseEntityCallback.EVENT.register((player, world, hand, target, hit) -> {
            var stack = player.getItemInHand(hand);
            EntityType<? extends Mob> replacement;
            if (target.getType() == EntityType.PARROT && id("raw_lamprey").equals(BuiltInRegistries.ITEM.getKey(stack.getItem())))
                replacement = MYSTIA;
            else if (target.getType() == EntityType.BAT && id("scarlet_devil_cake").equals(BuiltInRegistries.ITEM.getKey(stack.getItem())))
                replacement = REMILIA;
            else return InteractionResult.PASS;
            if (!world.isClientSide) {
                var mob = replacement.create(world);
                if (mob == null) return InteractionResult.PASS;
                mob.moveTo(target.getX(), target.getY(), target.getZ(), target.getYRot(), 0);
                if (!world.addFreshEntity(mob)) return InteractionResult.PASS;
                target.discard();
                if (!player.getAbilities().instabuild) stack.shrink(1);
            }
            return InteractionResult.sidedSuccess(world.isClientSide);
        });
    }

    static void register() {
        ReimuFeeding.register();
        registerFoodConversions();
        FabricDefaultAttributeRegistry.register(RUMIA, RumiaEntity.attributes());
        Registry.register(BuiltInRegistries.ITEM, id("rumia_spawn_egg"),
                new SpawnEggItem(RUMIA, 0x413734, 0xA55064, new Item.Properties()));
        FabricDefaultAttributeRegistry.register(REIMU, ReimuEntity.attributes());
        Registry.register(BuiltInRegistries.ITEM, id("hakurei_reimu_spawn_egg"),
                new SpawnEggItem(REIMU, 0xA93937, 0xFAF5F2, new Item.Properties()));
        FabricDefaultAttributeRegistry.register(CIRNO, CirnoEntity.attributes());
        Registry.register(BuiltInRegistries.ITEM, id("cirno_spawn_egg"),
                new SpawnEggItem(CIRNO, 0x5676AF, 0xB6ECF1, new Item.Properties()));
        ServerLivingEntityEvents.AFTER_DEATH.register((target, source) -> {
            var attacker = source.getEntity();
            if (target instanceof Frog frog
                    && (attacker instanceof CirnoEntity || CirnoHairbandItem.isWornBy(attacker))) {
                frog.getVariant().unwrapKey().map(key -> FROZEN_FROGS.get(key.location().getPath())).ifPresent(target::spawnAtLocation);
            }
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((target, source, base, taken, blocked) -> {
            if (taken > 0 && !blocked && CirnoHairbandItem.isWornBy(source.getEntity()) && DanmakuDamage.isMagic(source))
                CirnoHairbandItem.chill(target, source.getEntity(), Integer.MAX_VALUE);
        });
    }
}
