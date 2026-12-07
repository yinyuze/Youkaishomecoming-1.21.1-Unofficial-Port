package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.sensing.GolemSensor;
import net.minecraft.world.entity.ai.village.ReputationEventType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class ReimuResponse {
    private static final TagKey<Item> APPARENT_FLESH = TagKey.create(Registries.ITEM, id("apparent_flesh_food"));

    private ReimuResponse() {}

    static void register() {
        ServerLivingEntityEvents.AFTER_DAMAGE.register((target, source, base, taken, blocked) -> {
            if (!(target instanceof Villager) || !(source.getEntity() instanceof ServerPlayer player)
                    || !isYoukai(player) || !HomecomingConfig.reimuSummonKill()
                    || taken <= 0 || blocked || player.level().dimension() != Level.OVERWORLD) return;
            if (!witnesses(player.serverLevel(), player, 16, false).isEmpty()) warn(player, "hurt_warn", "reimu_warn");
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((target, source) -> {
            if (target instanceof Villager && source.getEntity() instanceof LivingEntity attacker
                    && isYoukai(attacker) && HomecomingConfig.reimuSummonKill()) respond(attacker, 16, false);
        });
    }

    public static void ate(LivingEntity eater, ItemStack stack) {
        if (eater instanceof ServerPlayer player && stack.is(APPARENT_FLESH)) respond(player, 24, true);
    }

    private static boolean isYoukai(LivingEntity entity) {
        return entity.hasEffect(FleshFoods.YOUKAIFYING) || entity.hasEffect(DanmakuGraze.YOUKAIFIED);
    }

    private static List<Villager> witnesses(ServerLevel level, LivingEntity suspect, int range, boolean requiresSight) {
        return level.getEntitiesOfClass(Villager.class, suspect.getBoundingBox().inflate(range),
                villager -> villager.isAlive() && !villager.hasEffect(Hypnosis.EFFECT)
                        && (!requiresSight || villager.hasLineOfSight(suspect)));
    }

    private static void respond(LivingEntity suspect, int range, boolean eating) {
        if (!(suspect.level() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) return;
        var witnesses = witnesses(level, suspect, range, eating);
        if (witnesses.isEmpty()) return;
        boolean summon = !eating || HomecomingConfig.reimuSummonFlesh()
                && suspect instanceof ServerPlayer player && !warn(player, "flesh_warn", "reimu_flesh");
        if (summon && suspect.canBeSeenAsEnemy() && summonMaiden(level, suspect)) witnesses.forEach(GolemSensor::golemDetected);
        for (var witness : witnesses) {
            level.broadcastEntityEvent(witness, EntityEvent.VILLAGER_ANGRY);
            level.onReputationEvent(ReputationEventType.VILLAGER_KILLED, suspect, witness);
        }
    }

    private static boolean warn(ServerPlayer player, String flag, String message) {
        if (KoishiHatItem.hideFromMaiden(player)) return true;
        var advancement = player.server.getAdvancements().get(id(flag));
        if (advancement == null || !player.getAdvancements().award(advancement, flag)) return false;
        player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100));
        player.displayClientMessage(Component.translatable("youkaishomecoming.msg." + message).withStyle(ChatFormatting.RED), true);
        return true;
    }

    private static boolean summonMaiden(ServerLevel level, LivingEntity suspect) {
        if (suspect instanceof ServerPlayer player) {
            if (KoishiHatItem.hideFromMaiden(player)) return false;
            KoishiHatItem.reveal(player);
        }
        var nearby = level.getEntitiesOfClass(Mob.class, suspect.getBoundingBox().inflate(32),
                mob -> mob.isAlive() && isMaiden(mob));
        if (!nearby.isEmpty()) {
            nearby.forEach(mob -> mob.setTarget(suspect));
            return false;
        }
        EntityType<? extends Mob> type = switch (suspect.getRandom().nextInt(3)) {
            case 0 -> CharacterContent.REIMU;
            case 1 -> CharacterContent.SANAE;
            default -> CharacterContent.MARISA;
        };
        var maiden = type.create(level);
        if (maiden == null) return false;
        var front = BlockPos.containing(suspect.position().add(suspect.getForward().scale(8)).add(0, 5, 0));
        if (!choosePosition(level, suspect, maiden, front, 8)
                && !choosePosition(level, suspect, maiden, suspect.blockPosition().above(5), 16)) return false;
        maiden.setTarget(suspect);
        return level.addFreshEntity(maiden);
    }

    private static boolean choosePosition(ServerLevel level, LivingEntity suspect, Mob maiden, BlockPos around, int range) {
        var random = suspect.getRandom();
        for (int attempt = 0; attempt < 16; attempt++) {
            var pos = around.offset(random.nextInt(-range, range), random.nextInt(-5, 5), random.nextInt(-range, range));
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos)) continue;
            maiden.moveTo(pos, 0, 0);
            if (level.noCollision(maiden) && maiden.hasLineOfSight(suspect)) return true;
        }
        return false;
    }

    static int tickMaidenAbsence(Mob maiden, int idleTicks, int absentSeconds) {
        if (idleTicks <= 100 || maiden.tickCount % 20 != 0) return absentSeconds;
        var nearby = maiden.level().getNearestPlayer(maiden, 32);
        if (nearby != null && !nearby.isSpectator()) return 0;
        if (++absentSeconds > 30) maiden.discard();
        return absentSeconds;
    }

    static boolean isMaiden(Mob mob) {
        return mob instanceof ReimuEntity || mob instanceof YoukaiBossEntity boss
                && (boss.character() == YoukaiBossEntity.Character.SANAE || boss.character() == YoukaiBossEntity.Character.MARISA);
    }
}
