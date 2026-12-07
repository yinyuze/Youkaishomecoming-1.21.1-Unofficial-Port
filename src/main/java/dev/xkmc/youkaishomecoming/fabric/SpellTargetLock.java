package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class SpellTargetLock {
    private static final int RANGE = 64;
    private static final int GRACE_TICKS = 10;
    private static final double MAX_ANGLE = Math.cos(Math.toRadians(5));
    private static final AttachmentType<SpellTargetLock> LOCK =
            AttachmentRegistry.create(YoukaisHomecoming.id("spell_target_lock"));

    private @Nullable LivingEntity target;
    private long lastSeen;

    private SpellTargetLock() {
    }

    static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (var player : server.getPlayerList().getPlayers()) update(player);
        });
    }

    static @Nullable LivingEntity update(Player player) {
        if (player.getMainHandItem().getItem() instanceof CharacterSpellItem) return current(player);
        if (player.hasAttached(LOCK)) player.removeAttached(LOCK);
        return null;
    }

    static @Nullable LivingEntity current(Player player) {
        var lock = player.getAttachedOrCreate(LOCK, SpellTargetLock::new);
        return lock.acquire(player);
    }

    private @Nullable LivingEntity acquire(Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 view = player.getViewVector(1);
        Vec3 ray = view.scale(RANGE);
        var bounds = player.getBoundingBox().expandTowards(ray).inflate(1);
        var hit = ProjectileUtil.getEntityHitResult(player, eye, eye.add(ray), bounds,
                SpellTargetLock::valid, RANGE * RANGE);
        long now = player.level().getGameTime();
        if (hit != null && hit.getEntity() instanceof LivingEntity living) {
            target = living;
            lastSeen = now;
        } else if (!canRetain(player, eye, view, now)) {
            target = null;
        }
        return target;
    }

    private boolean canRetain(Player player, Vec3 eye, Vec3 view, long now) {
        if (target == null || !valid(target) || target.level() != player.level()
                || now < lastSeen || now - lastSeen >= GRACE_TICKS) return false;
        Vec3 offset = CharacterSpellItem.center(target).subtract(eye);
        double distanceSquared = offset.lengthSqr();
        if (distanceSquared > RANGE * RANGE) return false;
        double forward = offset.dot(view);
        return forward > 0 && (forward >= Math.sqrt(distanceSquared) * MAX_ANGLE
                || distanceSquared - forward * forward <= 9);
    }

    private static boolean valid(Entity entity) {
        return entity instanceof LivingEntity living && living.isAlive() && !living.isSpectator();
    }
}
