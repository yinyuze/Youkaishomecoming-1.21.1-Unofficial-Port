package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

public final class YoukaisHomecoming implements ModInitializer {
    public static final String MOD_ID = "youkaishomecoming";
    public static final ParticleType<DanmakuPoof> DANMAKU_POOF = DanmakuPoof.TYPE;

    public static final EntityType<DanmakuBullet> BULLET = Registry.register(
            BuiltInRegistries.ENTITY_TYPE, id("danmaku_bullet"),
            EntityType.Builder.<DanmakuBullet>of(DanmakuBullet::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).clientTrackingRange(8).updateInterval(1 << 16).noSave()
                    .build(id("danmaku_bullet").toString()));

    public static final EntityType<DanmakuLaser> LASER = Registry.register(
            BuiltInRegistries.ENTITY_TYPE, id("danmaku_laser"),
            EntityType.Builder.<DanmakuLaser>of(DanmakuLaser::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).clientTrackingRange(8).updateInterval(1 << 16).noSave()
                    .build(id("danmaku_laser").toString()));

    static final ReimuSpellItem REIMU_SPELL = Registry.register(
            BuiltInRegistries.ITEM, id("spell_reimu"), new ReimuSpellItem(new Item.Properties().stacksTo(1)));

    static final MarisaSpellItem MARISA_SPELL = Registry.register(
            BuiltInRegistries.ITEM, id("spell_marisa"), new MarisaSpellItem(new Item.Properties().stacksTo(1)));

    static final SanaeSpellItem SANAE_SPELL = Registry.register(
            BuiltInRegistries.ITEM, id("spell_sanae"), new SanaeSpellItem(new Item.Properties().stacksTo(1)));

    static final YukariButterflySpellItem YUKARI_BUTTERFLY_SPELL = Registry.register(
            BuiltInRegistries.ITEM, id("spell_yukari_butterfly"),
            new YukariButterflySpellItem(new Item.Properties().stacksTo(1)));

    static final YukariLaserSpellItem YUKARI_LASER_SPELL = Registry.register(
            BuiltInRegistries.ITEM, id("spell_yukari_laser"), new YukariLaserSpellItem(new Item.Properties().stacksTo(1)));

    static final MystiaSpellItem MYSTIA_SPELL = Registry.register(
            BuiltInRegistries.ITEM, id("spell_mystia"), new MystiaSpellItem(new Item.Properties().stacksTo(1)));

    static final KoishiSpellItem KOISHI_SPELL = Registry.register(
            BuiltInRegistries.ITEM, id("spell_koishi"), new KoishiSpellItem(new Item.Properties().stacksTo(1)));

    static final RemiliaSpellItem REMILIA_SPELL = Registry.register(
            BuiltInRegistries.ITEM, id("spell_remilia"), new RemiliaSpellItem(new Item.Properties().stacksTo(1)));

    static final ClownpieceSpellItem CLOWNPIECE_SPELL = Registry.register(
            BuiltInRegistries.ITEM, id("spell_clownpiece"), new ClownpieceSpellItem(new Item.Properties().stacksTo(1)));

    public static final DataComponentType<CustomSpellSettings> SPELL_SETTINGS = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE, id("spell_settings"),
            DataComponentType.<CustomSpellSettings>builder()
                    .persistent(CustomSpellSettings.CODEC)
                    .networkSynchronized(ByteBufCodecs.fromCodec(CustomSpellSettings.CODEC)).build());

    static final CustomDanmakuSpellItem CUSTOM_RING = Registry.register(
            BuiltInRegistries.ITEM, id("custom_spell_ring"), new CustomDanmakuSpellItem(new Item.Properties().stacksTo(1), false));
    static final CustomDanmakuSpellItem CUSTOM_HOMING = Registry.register(
            BuiltInRegistries.ITEM, id("custom_spell_homing"), new CustomDanmakuSpellItem(new Item.Properties().stacksTo(1), true));
    public static final Item REIMU_HAIRBAND = Registry.register(
            BuiltInRegistries.ITEM, id("reimu_hairband"), new ReimuHairbandItem(new Item.Properties().rarity(Rarity.EPIC)));

    @Override
    public void onInitialize() {
        DanmakuItem.registerAll();
        LaserItem.registerAll();
        CharacterContent.register();
        HomecomingFood.register();
        Hypnosis.register();
        ReimuResponse.register();
        CharacterReputation.register();
        dev.xkmc.youkaishomecoming.fabric.world.StructureLootProcessor.register();
        dev.xkmc.youkaishomecoming.fabric.world.FlatGroundStructure.register();
        dev.xkmc.youkaishomecoming.fabric.world.PathTreePlacement.register();
        DanmakuGraze.register();
        DanmakuBattle.register();
        HomecomingConfig.register();
        MaidTargetRules.register();
        HeadEquipment.register();
        KoishiAmbush.register();
        FrogHats.register();
        ReimuHairbandFlight.register();
        SpellSettingsUpdate.register();
        SpellTargetLock.register();
        REIMU_SPELL.registerTickHandler();
        MARISA_SPELL.registerTickHandler();
        SANAE_SPELL.registerTickHandler();
        YUKARI_BUTTERFLY_SPELL.registerTickHandler();
        YUKARI_LASER_SPELL.registerTickHandler();
        MYSTIA_SPELL.registerTickHandler();
        KOISHI_SPELL.registerTickHandler();
        REMILIA_SPELL.registerTickHandler();
        CLOWNPIECE_SPELL.registerTickHandler();
        CUSTOM_RING.registerTickHandler();
        CUSTOM_HOMING.registerTickHandler();
        CreativeModeTab tab = FabricItemGroup.builder()
                .title(Component.translatable("itemGroup.youkaishomecoming.danmaku"))
.icon(() -> redCircle().getDefaultInstance())
                .displayItems((params, output) -> {
                    output.accept(REIMU_HAIRBAND);
                    output.accept(CharacterContent.RUMIA_HAIRBAND);
                    output.accept(CharacterContent.CIRNO_HAIRBAND);
                    output.accept(CharacterContent.CIRNO_WINGS);
                    output.accept(CharacterContent.KOISHI_HAT);
                    output.accept(FrogHats.STRAW);
                    output.accept(FrogHats.SUWAKO);
                    output.accept(TeaGarden.CAMELLIA);
                    output.accept(REIMU_SPELL);
                    output.accept(MARISA_SPELL);
                    output.accept(SANAE_SPELL);
                    output.accept(YUKARI_BUTTERFLY_SPELL);
                    output.accept(YUKARI_LASER_SPELL);
                    output.accept(MYSTIA_SPELL);
                    output.accept(KOISHI_SPELL);
                    output.accept(REMILIA_SPELL);
                    output.accept(CLOWNPIECE_SPELL);
                    output.accept(CUSTOM_RING);
                    output.accept(CUSTOM_HOMING);
                    DanmakuItem.addToTab(output);
                    LaserItem.addToTab(output);
                })
                .build();
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("danmaku"), tab);
    }

    public static boolean isDanmakuItem(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof DanmakuItem || item instanceof LaserItem || item instanceof CharacterSpellItem;
    }

    public static LivingEntity highlightedSpellTarget(Player player) {
        return SpellTargetLock.update(player);
    }

    public static Item redCircle() {
        return DanmakuItem.get(DanmakuShape.CIRCLE, DyeColor.RED);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
