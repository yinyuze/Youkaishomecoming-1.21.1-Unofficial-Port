package dev.xkmc.youkaishomecoming.fabric;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.function.BiConsumer;

public final class DanmakuGraze {
    private static final int POWER_CAP = 2000;
    private static final double GRAZE_RANGE = 1.5;
    private static final AttachmentType<Integer> POWER = AttachmentRegistry.<Integer>builder()
            .persistent(Codec.intRange(0, POWER_CAP))
            .syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly())
            .buildAndRegister(YoukaisHomecoming.id("danmaku_power"));
    private static final AttachmentType<Long> LAST_SOUND = AttachmentRegistry.create(YoukaisHomecoming.id("graze_sound_tick"));

    public static final Holder<MobEffect> YOUKAIFIED = Registry.registerForHolder(
            BuiltInRegistries.MOB_EFFECT, YoukaisHomecoming.id("youkaified"), new CharacterEffect(false));
    public static final Holder<MobEffect> FAIRY = Registry.registerForHolder(
            BuiltInRegistries.MOB_EFFECT, YoukaisHomecoming.id("fairy"), new CharacterEffect(true));
    private static final SoundEvent SOUND = Registry.register(BuiltInRegistries.SOUND_EVENT,
            YoukaisHomecoming.id("graze"), SoundEvent.createVariableRangeEvent(YoukaisHomecoming.id("graze")));

    private DanmakuGraze() {
    }

    static void register() {
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> DanmakuGrazePlayers.clear());
    }

    public static boolean eligible(Player player) {
        return player.hasEffect(YOUKAIFIED) || player.hasEffect(FAIRY);
    }

    public static int power(Player player) {
        return player.getAttachedOrElse(POWER, 0);
    }

    static void setPower(Player player, int power) {
        int limit = HomecomingConfig.battleRules().maxPower() * 100;
        player.setAttached(POWER, Math.clamp(power, 0, limit));
    }

    static AABB hitBox(Player player, double radius) {
        AABB box = player.getBoundingBox();
        if (player.hasEffect(FAIRY)) {
            box = box.deflate(box.getXsize() * 0.25, box.getYsize() * 0.25, box.getZsize() * 0.25);
        }
        // NeoForge's hat supplies -0.1 to the hitbox offset. The collision formula
        // adds the signed value on the minimum side and subtracts it on the maximum side.
        double offset = ReimuHairbandItem.wornCount(player) * 0.1;
        if (offset > 0) {
            box = new AABB(box.minX - offset, box.minY - offset * 2, box.minZ - offset,
                    box.maxX + offset, box.maxY, box.maxZ + offset);
        }
        return box.inflate(radius);
    }

    static boolean canGraze(Player player) {
        return eligible(player) && !player.isSpectator() && !player.getAbilities().invulnerable && !DanmakuBattle.isProtected(player);
    }

    public static boolean isGraze(Player player, Vec3 start, Vec3 end, double radius) {
        if (!canGraze(player)) return false;
        AABB hitBox = hitBox(player, radius);
        return intersects(player.getBoundingBox().inflate(radius + GRAZE_RANGE), start, end)
                && !intersects(hitBox, start, end);
    }

    static boolean intersects(AABB box, Vec3 start, Vec3 end) {
        return box.contains(start) || box.clip(start, end).isPresent();
    }

    static void record(ServerPlayer player) {
        var rules = HomecomingConfig.battleRules();
        double multiplier = rules.grazeEffectiveness();
        int gains = (int) multiplier;
        if (multiplier - gains > 0 && player.getRandom().nextDouble() < multiplier - gains) gains++;
        for (int i = 0; i < gains; i++) {
            int power = power(player);
            if (power < rules.maxPower() * 100) setPower(player, power + 1);
            else DanmakuBattle.overflowGraze(player);
        }
        long now = player.level().getGameTime();
        if (player.getAttachedOrElse(LAST_SOUND, Long.MIN_VALUE) != now) {
            player.setAttached(LAST_SOUND, now);
            player.playNotifySound(SOUND, SoundSource.PLAYERS, 0.7F, 1);
        }
    }

    private static final class CharacterEffect extends MobEffect {
        private final boolean fairy;

        private CharacterEffect(boolean fairy) {
            super(MobEffectCategory.NEUTRAL, fairy ? 0x88ccff : 0x8b4513);
            this.fairy = fairy;
        }

        @Override
        public void createModifiers(int amplifier, BiConsumer<Holder<Attribute>, AttributeModifier> output) {
            var rules = HomecomingConfig.transformationRules();
            String name = fairy ? "fairy" : "youkaified";
            output.accept(Attributes.MAX_HEALTH, new AttributeModifier(YoukaisHomecoming.id(name),
                    fairy ? rules.fairyHealthReduction() : rules.youkaifiedHealthBonus(),
                    fairy ? AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL : AttributeModifier.Operation.ADD_VALUE));
            output.accept(Attributes.ATTACK_DAMAGE, new AttributeModifier(YoukaisHomecoming.id(name + "_atk"),
                    fairy ? rules.fairyAttackReduction() : rules.youkaifiedAttackBonus(),
                    fairy ? AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL : AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            output.accept(Attributes.MOVEMENT_SPEED, new AttributeModifier(YoukaisHomecoming.id(name + "_spd"),
                    fairy ? rules.fairySpeedBonus() : rules.youkaifiedSpeedBonus(), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }

        @Override
        public void addAttributeModifiers(AttributeMap attributes, int amplifier) {
            createModifiers(amplifier, (attribute, modifier) -> {
                var instance = attributes.getInstance(attribute);
                if (instance != null) instance.addOrUpdateTransientModifier(modifier);
            });
        }

        @Override
        public void removeAttributeModifiers(AttributeMap attributes) {
            createModifiers(0, (attribute, modifier) -> {
                var instance = attributes.getInstance(attribute);
                if (instance != null) instance.removeModifier(modifier.id());
            });
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            return !fairy && duration % 20 == 0;
        }

        @Override
        public boolean applyEffectTick(LivingEntity entity, int amplifier) {
            if (entity instanceof Player player && !entity.level().isClientSide) {
                player.causeFoodExhaustion(0.02F);
                int hunger = player.getFoodData().getFoodLevel();
                if (hunger < 10) player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 40, 0, true, true));
                if (hunger < 6) player.removeEffect(YOUKAIFIED);
            }
            return true;
        }
    }
}
