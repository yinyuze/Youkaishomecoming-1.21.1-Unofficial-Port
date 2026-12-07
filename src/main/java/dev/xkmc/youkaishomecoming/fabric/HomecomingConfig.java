package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Properties;

public final class HomecomingConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger(YoukaisHomecoming.MOD_ID);
    private record ServerSettings(boolean hairbandFlight, int bulletCooldown, int laserCooldown,
                                  int spellCooldown, int laserDuration, CustomSpellRules customSpells, BattleRules battle) {
    }

    private static final CustomSpellRules DEFAULT_CUSTOM_SPELLS = new CustomSpellRules(60, 32, 8);
    private static final EquipmentTooltipRules DEFAULT_EQUIPMENT_TOOLTIPS = new EquipmentTooltipRules(3, 3);
    private static ServerSettings server = new ServerSettings(true, 20, 80, 40, 100, DEFAULT_CUSTOM_SPELLS,
            new BattleRules(10, 4, 1, 60, 30, 1, 2, 1));
    private static boolean exRumiaConversion = true;
    private static boolean rumiaHairbandDrop = true;
    private static boolean reimuSummonMoney = true;
    private static boolean enableReputationMechanic;
    private static boolean accessoriesSupportEnabled = true;
    private static boolean maidDanmakuAttackListOnly;
    private static boolean koishiAttackEnable;
    private static int koishiAttackCoolDown, koishiAttackDamage, koishiAttackBlockCount, koishiHatCooldown;
    private static double koishiAttackChance;
    private static int frogEatCountForHat = 3, frogWitnessSight, frogWitnessNear;
    private static boolean reimuSummonFlesh = true;
    private static boolean reimuSummonKill = true;
    private static int reimuSummonCost = 8;
    private static double danmakuHealOnHitTarget = 0.2;
    private static boolean enableExtraCoolDown = true;
    private static CustomSpellRules clientRules = DEFAULT_CUSTOM_SPELLS;
    private static EquipmentTooltipRules equipmentTooltipRules = DEFAULT_EQUIPMENT_TOOLTIPS;
    private static TransformationRules transformations = new TransformationRules(20, 0.5, 0.3, -0.5, -0.5, 0.2, 2);

    private HomecomingConfig() {
    }

    static void register() {
        PayloadTypeRegistry.playS2C().register(CustomSpellRules.TYPE, CustomSpellRules.CODEC);
        PayloadTypeRegistry.playS2C().register(EquipmentTooltipRules.TYPE, EquipmentTooltipRules.CODEC);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, minecraftServer) -> {
            if (ServerPlayNetworking.canSend(handler.player, CustomSpellRules.TYPE)) {
                ServerPlayNetworking.send(handler.player, server.customSpells());
            }
            if (ServerPlayNetworking.canSend(handler.player, EquipmentTooltipRules.TYPE)) {
                ServerPlayNetworking.send(handler.player, new EquipmentTooltipRules(koishiAttackBlockCount, frogEatCountForHat));
            }
        });
        ServerLifecycleEvents.SERVER_STARTING.register(ignored -> {
            var defaults = new Properties();
            defaults.setProperty("reimuHairbandFlightEnable", "true");
            defaults.setProperty("playerDanmakuCooldown", "20");
            defaults.setProperty("playerLaserCooldown", "80");
            defaults.setProperty("playerSpellCooldown", "40");
            defaults.setProperty("playerLaserDuration", "100");
            defaults.setProperty("customSpellMaxDuration", "60");
            defaults.setProperty("ringSpellDanmakuPerItemCost", "32");
            defaults.setProperty("homingSpellDanmakuPerItemCost", "8");
            defaults.setProperty("danmakuMaxResource", "10");
            defaults.setProperty("danmakuMaxPower", "4");
            defaults.setProperty("grazeEffectiveness", "1");
            defaults.setProperty("missInvulTime", "60");
            defaults.setProperty("bombInvulTime", "30");
            defaults.setProperty("maxPowerLossOnMiss", "1");
            defaults.setProperty("initialResource", "2");
            defaults.setProperty("initialPower", "1");
            defaults.setProperty("teaHealingPeriod", "60");
            defaults.setProperty("smoothingHealingFactor", "1.5");
            defaults.setProperty("udumbaraDuration", "200");
            defaults.setProperty("udumbaraHealingPeriod", "60");
            defaults.setProperty("udumbaraFullMoonReduction", "4");
            defaults.setProperty("higiHealingPeriod", "60");
            defaults.setProperty("youkaifyingTime", "1200");
            defaults.setProperty("youkaifyingThreshold", "6000");
            defaults.setProperty("youkaifiedDuration", "24000");
            defaults.setProperty("youkaifyingChance", "20");
            defaults.setProperty("youkaifyingConfusionTime", "200");
            defaults.setProperty("youkaifiedProlongation", "6000");
            defaults.setProperty("youkaifiedHealthBonus", "20");
            defaults.setProperty("youkaifiedAttackBonus", "0.5");
            defaults.setProperty("youkaifiedSpeedBonus", "0.3");
            defaults.setProperty("fairyHealthReduction", "-0.5");
            defaults.setProperty("fairyAttackReduction", "-0.5");
            defaults.setProperty("fairySpeedBonus", "0.2");
            defaults.setProperty("fairyHealingFactor", "2");
            defaults.setProperty("exRumiaConversion", "true");
            defaults.setProperty("rumiaHairbandDrop", "true");
            defaults.setProperty("reimuSummonMoney", "true");
            defaults.setProperty("enableReputationMechanic", "false");
            defaults.setProperty("accessoriesSupportEnabled", "true");
            defaults.setProperty("maidDanmakuAttackListOnly", "false");
            defaults.setProperty("koishiAttackEnable", "true");
            defaults.setProperty("koishiAttackCoolDown", "6000");
            defaults.setProperty("koishiAttackChance", "0.001");
            defaults.setProperty("koishiAttackDamage", "100");
            defaults.setProperty("koishiAttackBlockCount", "3");
            defaults.setProperty("koishiHatCooldown", "200");
            defaults.setProperty("frogEatCountForHat", "3");
            defaults.setProperty("frogEatRaiderVillagerSightRange", "20");
            defaults.setProperty("frogEatRaiderVillagerNoSightRange", "10");
            defaults.setProperty("reimuSummonFlesh", "true");
            defaults.setProperty("reimuSummonKill", "true");
            defaults.setProperty("reimuSummonCost", "8");
            defaults.setProperty("danmakuHealOnHitTarget", "0.2");
            defaults.setProperty("enableExtraCoolDown", "true");
            var properties = load("server", defaults);
            exRumiaConversion = flag(properties, "exRumiaConversion", true);
            rumiaHairbandDrop = flag(properties, "rumiaHairbandDrop", true);
            reimuSummonMoney = flag(properties, "reimuSummonMoney", true);
            enableReputationMechanic = flag(properties, "enableReputationMechanic", false);
            accessoriesSupportEnabled = flag(properties, "accessoriesSupportEnabled", true);
            maidDanmakuAttackListOnly = flag(properties, "maidDanmakuAttackListOnly", false);
            koishiAttackEnable = flag(properties, "koishiAttackEnable", true);
            koishiAttackCoolDown = (int) number(properties, "koishiAttackCoolDown", 6000, 1, 1000000, true);
            koishiAttackChance = number(properties, "koishiAttackChance", 0.001, 0, 1, false);
            koishiAttackDamage = (int) number(properties, "koishiAttackDamage", 100, 0, 100000000, true);
            koishiAttackBlockCount = (int) number(properties, "koishiAttackBlockCount", 3, 0, 100, true);
            koishiHatCooldown = (int) number(properties, "koishiHatCooldown", 200, 0, 100000, true);
            frogEatCountForHat = (int) number(properties, "frogEatCountForHat", 3, 1, 10, true);
            frogWitnessSight = (int) number(properties, "frogEatRaiderVillagerSightRange", 20, 1, 64, true);
            frogWitnessNear = (int) number(properties, "frogEatRaiderVillagerNoSightRange", 10, 1, 64, true);
            reimuSummonFlesh = flag(properties, "reimuSummonFlesh", true);
            reimuSummonKill = flag(properties, "reimuSummonKill", true);
            reimuSummonCost = (int) number(properties, "reimuSummonCost", 8, 1, 100000, true);
            danmakuHealOnHitTarget = number(properties, "danmakuHealOnHitTarget", 0.2, 0, 1, false);
            enableExtraCoolDown = flag(properties, "enableExtraCoolDown", true);
            transformations = new TransformationRules(
                    number(properties, "youkaifiedHealthBonus", 20, 0, 1000, false),
                    number(properties, "youkaifiedAttackBonus", 0.5, 0, 100, false),
                    number(properties, "youkaifiedSpeedBonus", 0.3, 0, 100, false),
                    number(properties, "fairyHealthReduction", -0.5, -1, 100, false),
                    number(properties, "fairyAttackReduction", -0.5, -1, 100, false),
                    number(properties, "fairySpeedBonus", 0.2, -1, 100, false),
                    number(properties, "fairyHealingFactor", 2, 1, 100, false));
            TeaEffects.configure(properties);
            LunarGarden.configure(properties);
            FleshFoods.configure(properties);
            HigiEffect.configure(properties);
            server = new ServerSettings(flag(properties, "reimuHairbandFlightEnable", true),
                    integer(properties, "playerDanmakuCooldown", 20),
                    integer(properties, "playerLaserCooldown", 80),
                    integer(properties, "playerSpellCooldown", 40),
                    integer(properties, "playerLaserDuration", 100),
                    new CustomSpellRules((int) number(properties, "customSpellMaxDuration", 60, 1, 1000, true),
                            (int) number(properties, "ringSpellDanmakuPerItemCost", 32, 1, 1024, true),
                            (int) number(properties, "homingSpellDanmakuPerItemCost", 8, 1, 1024, true)),
                    new BattleRules((int) number(properties, "danmakuMaxResource", 10, 4, 20, true),
                            (int) number(properties, "danmakuMaxPower", 4, 1, 20, true),
                            number(properties, "grazeEffectiveness", 1, 0, 10, false),
                            (int) number(properties, "missInvulTime", 60, 10, 100, true),
                            (int) number(properties, "bombInvulTime", 30, 10, 100, true),
                            number(properties, "maxPowerLossOnMiss", 1, 0, 10, false),
                            (int) number(properties, "initialResource", 2, 0, 10, true),
                            (int) number(properties, "initialPower", 1, 0, 10, true)));
        });
    }

    static boolean hairbandFlight() {
        return server.hairbandFlight();
    }

    static boolean exRumiaConversion() { return exRumiaConversion; }

    static boolean rumiaHairbandDrop() { return rumiaHairbandDrop; }

    static boolean reimuSummonMoney() { return reimuSummonMoney; }

    public static boolean reputationEnabled() { return enableReputationMechanic; }
    public static boolean accessoriesSupportEnabled() { return accessoriesSupportEnabled; }
    static boolean maidDanmakuAttackListOnly() { return maidDanmakuAttackListOnly; }
    static boolean koishiAttackEnable() { return koishiAttackEnable; }
    static int koishiAttackCoolDown() { return koishiAttackCoolDown; }
    static int koishiAttackDamage() { return koishiAttackDamage; }
    static int koishiAttackBlockCount() { return koishiAttackBlockCount; }
    static int koishiHatCooldown() { return koishiHatCooldown; }
    static double koishiAttackChance() { return koishiAttackChance; }
    static int frogEatCountForHat() { return frogEatCountForHat; }
    static int frogWitnessSight() { return frogWitnessSight; }
    static int frogWitnessNear() { return frogWitnessNear; }

    static boolean reimuSummonFlesh() { return reimuSummonFlesh; }

    static boolean reimuSummonKill() { return reimuSummonKill; }

    static int reimuSummonCost() { return reimuSummonCost; }

    static float danmakuHealOnHitTarget() { return (float) danmakuHealOnHitTarget; }

    static boolean enableExtraCoolDown() { return enableExtraCoolDown; }

    static int bulletCooldown() {
        return server.bulletCooldown();
    }

    static int laserCooldown() {
        return server.laserCooldown();
    }

    static int spellCooldown() {
        return server.spellCooldown();
    }

    static int laserDuration() {
        return server.laserDuration();
    }

    public static CustomSpellRules customSpellRules(boolean clientSide) {
        return clientSide ? clientRules : server.customSpells();
    }

    static BattleRules battleRules() {
        return server.battle();
    }

    static TransformationRules transformationRules() {
        return transformations;
    }

    record TransformationRules(double youkaifiedHealthBonus, double youkaifiedAttackBonus, double youkaifiedSpeedBonus,
                               double fairyHealthReduction, double fairyAttackReduction, double fairySpeedBonus,
                               double fairyHealingFactor) {}

    record BattleRules(int maxResource, int maxPower, double grazeEffectiveness, int missInvulTime, int bombInvulTime,
                       double maxPowerLossOnMiss, int initialResource, int initialPower) {
    }

    public static void updateClientRules(CustomSpellRules rules) {
        clientRules = rules;
    }

    public static void resetClientRules() {
        clientRules = DEFAULT_CUSTOM_SPELLS;
        equipmentTooltipRules = DEFAULT_EQUIPMENT_TOOLTIPS;
    }

    static EquipmentTooltipRules equipmentTooltipRules() {
        return equipmentTooltipRules;
    }

    public static void updateEquipmentTooltipRules(EquipmentTooltipRules rules) {
        equipmentTooltipRules = rules;
    }

    public record EquipmentTooltipRules(int koishiBlocks, int frogRaiders) implements CustomPacketPayload {
        public static final Type<EquipmentTooltipRules> TYPE = new Type<>(YoukaisHomecoming.id("equipment_tooltip_rules"));
        public static final StreamCodec<RegistryFriendlyByteBuf, EquipmentTooltipRules> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, EquipmentTooltipRules::koishiBlocks,
                ByteBufCodecs.VAR_INT, EquipmentTooltipRules::frogRaiders,
                EquipmentTooltipRules::new);

        @Override
        public Type<EquipmentTooltipRules> type() {
            return TYPE;
        }
    }

    public record CustomSpellRules(int maxDuration, int ringPerItem, int homingPerItem) implements CustomPacketPayload {
        public static final Type<CustomSpellRules> TYPE = new Type<>(YoukaisHomecoming.id("custom_spell_rules"));
        public static final StreamCodec<RegistryFriendlyByteBuf, CustomSpellRules> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, CustomSpellRules::maxDuration,
                ByteBufCodecs.VAR_INT, CustomSpellRules::ringPerItem,
                ByteBufCodecs.VAR_INT, CustomSpellRules::homingPerItem,
                CustomSpellRules::new);

        @Override
        public Type<CustomSpellRules> type() {
            return TYPE;
        }

        public boolean permits(CustomSpellSettings settings) {
            return settings.duration() <= maxDuration;
        }

        public int cost(CustomSpellSettings settings, boolean homing) {
            int perItem = homing ? homingPerItem : ringPerItem;
            return settings.branches() * settings.steps() / perItem + 1;
        }
    }

    private static int integer(Properties properties, String name, int fallback) {
        return (int) number(properties, name, fallback, 5, 1000, true);
    }

    public static Properties load(String side, Properties defaults) {
        var path = FabricLoader.getInstance().getConfigDir().resolve("youkaishomecoming-" + side + ".properties");
        var properties = new Properties();
        try {
            if (Files.exists(path)) {
                try (var reader = Files.newBufferedReader(path)) {
                    properties.load(reader);
                }
            }
            boolean changed = false;
            for (String key : defaults.stringPropertyNames()) {
                if (properties.putIfAbsent(key, defaults.getProperty(key)) == null) changed = true;
            }
            if (changed) {
                Files.createDirectories(path.getParent());
                try (var writer = Files.newBufferedWriter(path)) {
                    properties.store(writer, "Youkai's Homecoming " + side + " settings");
                }
            }
            return properties;
        } catch (IOException | IllegalArgumentException exception) {
            LOGGER.warn("Could not load {}", path, exception);
            return defaults;
        }
    }

    public static boolean flag(Properties properties, String name, boolean fallback) {
        String value = properties.getProperty(name, String.valueOf(fallback)).trim();
        if ("true".equalsIgnoreCase(value)) return true;
        if ("false".equalsIgnoreCase(value)) return false;
        LOGGER.warn("Invalid value for {}. Using {}.", name, fallback);
        return fallback;
    }

    public static double number(Properties properties, String name, double fallback, double min, double max, boolean whole) {
        String value = properties.getProperty(name);
        if (value == null) return fallback;
        try {
            double parsed = whole ? Integer.parseInt(value.trim()) : Double.parseDouble(value.trim());
            if (Double.isFinite(parsed) && parsed >= min && parsed <= max) return parsed;
        } catch (NumberFormatException ignored) {
        }
        LOGGER.warn("Invalid value for {}. Using {}.", name, fallback);
        return fallback;
    }
}
