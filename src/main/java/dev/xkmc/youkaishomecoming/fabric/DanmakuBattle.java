package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class DanmakuBattle {
    private static final AttachmentType<DanmakuBattle> BATTLE =
            AttachmentRegistry.create(YoukaisHomecoming.id("danmaku_battle"));
    private static final AttachmentType<Resources> RESOURCES = AttachmentRegistry.<Resources>builder()
            .syncWith(StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, Resources::lifeShards,
                    ByteBufCodecs.VAR_INT, Resources::bombShards,
                    ByteBufCodecs.VAR_INT, Resources::overflow,
                    ByteBufCodecs.VAR_LONG, Resources::protectedUntil,
                    Resources::new), AttachmentSyncPredicate.targetOnly())
            .buildAndRegister(YoukaisHomecoming.id("danmaku_battle_resources"));
    private static final int SHARDS = 5;
    private static final int POWER_LEVEL = 100;

    private final Set<UUID> opponents = new HashSet<>();
    private int bombs;
    private int lives;
    private int overflow;
    private int cycle;
    private long protectedUntil;

    private DanmakuBattle() {
    }

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (var player : server.getPlayerList().getPlayers()) {
                var state = player.getAttached(BATTLE);
                if (state != null) state.prune(player);
            }
        });
    }

    public static void enter(Player player, LivingEntity opponent) {
        if (!(player.level() instanceof ServerLevel) || opponent.level() != player.level() || !DanmakuGraze.eligible(player)) return;
        var state = player.getAttachedOrCreate(BATTLE, DanmakuBattle::new);
        state.prune(player);
        if (state.opponents.isEmpty()) {
            int initial = initialResources(player);
            state.bombs = Math.max(state.bombs, initial);
            state.lives = Math.max(state.lives, initial);
            DanmakuGraze.setPower(player, Math.max(DanmakuGraze.power(player), HomecomingConfig.battleRules().initialPower() * POWER_LEVEL));
        }
        if (state.opponents.add(opponent.getUUID())) state.publish(player);
    }

    public static boolean isProtected(Player player) {
        var state = resources(player);
        return state != null && DanmakuGraze.eligible(player)
                && player.level().getGameTime() < state.protectedUntil();
    }

    static void overflowGraze(Player player) {
        var state = player.getAttached(BATTLE);
        if (state == null) return;
        state.prune(player);
        if (state.opponents.isEmpty()) return;
        if (++state.overflow == POWER_LEVEL) {
            int maxResources = HomecomingConfig.battleRules().maxResource() * SHARDS;
            state.overflow = 0;
            state.cycle++;
            if (state.cycle == 3) {
                if (state.lives < maxResources) {
                    state.lives++;
                    state.cycle = 0;
                } else {
                    if (state.bombs < maxResources) state.bombs++;
                    state.cycle--;
                }
            } else {
                if (state.bombs < maxResources) state.bombs++;
                else if (state.lives < maxResources) state.cycle++;
            }
        }
        state.publish(player);
    }

    static boolean intercept(Player player, Entity attacker) {
        if (!(player.level() instanceof ServerLevel level) || attacker == null || !DanmakuGraze.eligible(player)
                || player.getAbilities().invulnerable || player.isSpectator()) return false;
        var state = player.getAttached(BATTLE);
        if (state == null) return false;
        state.prune(player);
        if (!state.opponents.contains(attacker.getUUID())) return false;
        if (isProtected(player)) return true;

        // Limit erasure to projectiles owned by the current battle opponents.
        var area = player.getBoundingBox().inflate(96);
        level.getEntitiesOfClass(DanmakuBullet.class, area,
                bullet -> state.owns(bullet.getOwner())).forEach(DanmakuPoof::erase);
        level.getEntitiesOfClass(DanmakuLaser.class, area,
                laser -> state.owns(laser.getOwner())).forEach(DanmakuPoof::erase);
        if (state.bombs >= SHARDS) {
            state.bombs -= SHARDS;
            state.protectedUntil = level.getGameTime() + HomecomingConfig.battleRules().bombInvulTime();
            state.publish(player);
            return true;
        }

        int power = DanmakuGraze.power(player);
        int maxPowerLoss = (int) (HomecomingConfig.battleRules().maxPowerLossOnMiss() * POWER_LEVEL);
        DanmakuGraze.setPower(player, power - Math.min(power / 2, maxPowerLoss));
        CharacterSpellItem.stopCasts(player);
        CharacterSpellItem.clearProjectiles(player);
        if (state.lives < SHARDS) return false;
        state.lives -= SHARDS;
        state.bombs = initialResources(player);
        state.protectedUntil = level.getGameTime() + HomecomingConfig.battleRules().missInvulTime();
        state.publish(player);
        return true;
    }

    private boolean owns(Entity owner) {
        return owner != null && opponents.contains(owner.getUUID());
    }

    private void prune(Player player) {
        if (opponents.isEmpty()) return;
        if (!DanmakuGraze.eligible(player)) {
            opponents.clear();
        } else if (player.level() instanceof ServerLevel level) {
            opponents.removeIf(id -> {
                Entity entity = level.getEntity(id);
                return entity == null || !entity.isAlive();
            });
        }
        if (opponents.isEmpty()) {
            protectedUntil = 0;
            CharacterSpellItem.stopCasts(player);
            CharacterSpellItem.clearProjectiles(player);
            player.removeAttached(RESOURCES);
        }
    }

    private void publish(Player player) {
        player.setAttached(RESOURCES, new Resources(lives, bombs, overflow, protectedUntil));
    }

    public static Resources resources(Player player) {
        return player.getAttached(RESOURCES);
    }

    private static int initialResources(Player player) {
        var rules = HomecomingConfig.battleRules();
        int initial = rules.initialResource() + ReimuHairbandItem.wornCount(player);
        return Math.min(rules.maxResource(), initial) * SHARDS;
    }

    public record Resources(int lifeShards, int bombShards, int overflow, long protectedUntil) {
        public double lives() {
            return (double) lifeShards / SHARDS;
        }

        public double bombs() {
            return (double) bombShards / SHARDS;
        }
    }
}
