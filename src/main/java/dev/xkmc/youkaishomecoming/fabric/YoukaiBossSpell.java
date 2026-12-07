package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

abstract class YoukaiBossSpell {
    protected final YoukaiBossEntity owner;
    protected int age;

    YoukaiBossSpell(YoukaiBossEntity owner) { this.owner = owner; }

    abstract void tick(ServerLevel level, LivingEntity target);

    void reset() { age = 0; }

    void hurt(ServerLevel level, LivingEntity attacker) {}

    protected Vec3 center() { return center(owner); }

    protected static Vec3 center(LivingEntity entity) { return CharacterSpellItem.center(entity); }

    protected static DanmakuOrientation crossSection(Vec3 forward) {
        var normal = DanmakuOrientation.of(forward);
        return new DanmakuOrientation(normal.up(), normal.forward(), normal.side());
    }

    protected void shot(ServerLevel level, Vec3 origin, Vec3 velocity, int lifetime, DanmakuShape shape, DyeColor color) {
        shot(level, origin, velocity, Vec3.ZERO, lifetime, shape, color);
    }

    protected void shot(ServerLevel level, Vec3 origin, Vec3 velocity, Vec3 acceleration, int lifetime,
                        DanmakuShape shape, DyeColor color) {
        DanmakuBullet.shoot(level, owner, origin, velocity, acceleration, lifetime, shape.damage, shape, color, true, true);
    }

    protected void beam(ServerLevel level, Vec3 origin, Vec3 velocity, DyeColor color, double range,
                        int warmup, int charge, int active, int fade, boolean attached) {
        DanmakuLaser.shootCreatureBeam(level, owner, origin, velocity, color, range, warmup, charge, active, fade, attached);
    }

    protected boolean teleport(ServerLevel level, Vec3 destination) {
        var oldPosition = owner.position();
        if (!level.hasChunkAt(BlockPos.containing(destination))
                || !level.noCollision(owner, owner.getBoundingBox().move(destination.subtract(oldPosition)))) return false;
        owner.teleportTo(destination.x, destination.y, destination.z);
        level.broadcastEntityEvent(owner, EntityEvent.TELEPORT);
        level.gameEvent(GameEvent.TELEPORT, owner.position(), GameEvent.Context.of(owner));
        if (!owner.isSilent()) {
            level.playSound(null, oldPosition.x, oldPosition.y, oldPosition.z, SoundEvents.ENDERMAN_TELEPORT, owner.getSoundSource(), 1, 1);
            owner.playSound(SoundEvents.ENDERMAN_TELEPORT, 1, 1);
        }
        return true;
    }
}
