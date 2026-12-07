package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

public final class DanmakuBullet extends Projectile {
    public static final ResourceKey<DamageType> DAMAGE_TYPE = DanmakuDamage.ORDINARY;
    private static final EntityDataAccessor<Integer> APPEARANCE =
            SynchedEntityData.defineId(DanmakuBullet.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER_ID =
            SynchedEntityData.defineId(DanmakuBullet.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Long> FIRST_MOVE_TICK =
            SynchedEntityData.defineId(DanmakuBullet.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> LAST_MOVE_TICK =
            SynchedEntityData.defineId(DanmakuBullet.class, EntityDataSerializers.LONG);

    private static final EntityDataAccessor<CompoundTag> TRAJECTORY =
            SynchedEntityData.defineId(DanmakuBullet.class, EntityDataSerializers.COMPOUND_TAG);

    private @Nullable SpellTrajectory trajectory;
    private float damage;
    private boolean passesWalls;
    private Set<Integer> piercedEntities;
    private Map<Integer, Integer> lastGraze;
    private @Nullable Consumer<Vec3> expiryAction;

    public DanmakuBullet(EntityType<? extends DanmakuBullet> type, Level level) {
        super(type, level);
        noCulling = true;
        setNoGravity(true);
    }

    public static boolean shoot(ServerLevel level, LivingEntity owner, Vec3 position, Vec3 velocity,
                                Vec3 acceleration, int lifetime, float damage, DanmakuShape shape,
                                DyeColor color, boolean passesWalls, boolean piercesEntities) {
        return shoot(level, owner, position, velocity, acceleration, lifetime, damage, shape, color,
                passesWalls, piercesEntities, 0);
    }

    static boolean shoot(ServerLevel level, LivingEntity owner, Vec3 position, Vec3 velocity,
                         Vec3 acceleration, int lifetime, float damage, DanmakuShape shape,
                         DyeColor color, boolean passesWalls, boolean piercesEntities, int delay) {
        return shoot(level, owner, position, velocity, acceleration, lifetime, damage, shape, color,
                passesWalls, piercesEntities, delay, null);
    }

    static boolean shoot(ServerLevel level, LivingEntity owner, Vec3 position, Vec3 velocity,
                         Vec3 acceleration, int lifetime, float damage, DanmakuShape shape,
                         DyeColor color, boolean passesWalls, boolean piercesEntities, int delay,
                         @Nullable Consumer<Vec3> expiryAction) {
        return spawn(level, owner, position, velocity, lifetime, damage, shape, color,
                passesWalls, piercesEntities, delay, new SpellTrajectory.Linear(position, velocity, acceleration), expiryAction);
    }

    static boolean shoot(ServerLevel level, LivingEntity owner, SpellTrajectory trajectory, int lifetime,
                         DanmakuShape shape, DyeColor color) {
        Vec3 origin = trajectory.at(0);
        Vec3 velocity = trajectory.at(1).subtract(origin);
        return spawn(level, owner, origin, velocity, lifetime, shape.damage, shape, color,
                true, true, 0, trajectory, null);
    }

    private static boolean spawn(ServerLevel level, LivingEntity owner, Vec3 position, Vec3 velocity,
                                 int lifetime, float damage, DanmakuShape shape,
                                 DyeColor color, boolean passesWalls, boolean piercesEntities, int delay,
                                 SpellTrajectory trajectory, @Nullable Consumer<Vec3> expiryAction) {
        DanmakuBullet bullet = new DanmakuBullet(YoukaisHomecoming.BULLET, level);
        bullet.entityData.set(TRAJECTORY, trajectory.save());
        bullet.setOwner(owner);
        bullet.entityData.set(OWNER_ID, owner.getId());
        bullet.setPos(position);
        bullet.setDeltaMovement(velocity);
        bullet.updateHeading(velocity);
        bullet.setOldPosAndRot();
        bullet.entityData.set(FIRST_MOVE_TICK, level.getGameTime() + delay);
        bullet.entityData.set(LAST_MOVE_TICK, level.getGameTime() + lifetime);
        bullet.damage = damage;
        bullet.expiryAction = expiryAction;
        bullet.passesWalls = passesWalls;
        if (piercesEntities) bullet.piercedEntities = new HashSet<>();
        bullet.entityData.set(APPEARANCE, shape.ordinal() * 16 + color.getId());
        return level.addFreshEntity(bullet);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(APPEARANCE, DyeColor.RED.getId());
        builder.define(OWNER_ID, 0);
        builder.define(FIRST_MOVE_TICK, Long.MIN_VALUE);
        builder.define(LAST_MOVE_TICK, Long.MIN_VALUE);
        builder.define(TRAJECTORY, new CompoundTag());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key == APPEARANCE) {
            refreshDimensions();
        } else if (key == TRAJECTORY) {
            trajectory = SpellTrajectory.load(entityData.get(TRAJECTORY));
        }
    }

    @Override
    public Entity getOwner() {
        return level().isClientSide ? level().getEntity(entityData.get(OWNER_ID)) : super.getOwner();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return super.getDimensions(pose).scale(shape().renderRadius() * 2);
    }

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        var velocity = new Vec3(packet.getXa(), packet.getYa(), packet.getZa());
        setDeltaMovement(velocity);
        updateHeading(velocity);
        setOldPosAndRot();
    }

    // The synced trajectory and start tick drive movement, including for clients that
    // first begin tracking the projectile after it has started moving.
    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        if (!level().isClientSide) super.lerpTo(x, y, z, yaw, pitch, steps);
    }

    @Override
    public void lerpMotion(double x, double y, double z) {
        if (!level().isClientSide) super.lerpMotion(x, y, z);
    }

    @Override
    public void tick() {
        super.tick();
        long now = level().getGameTime();
        if (now > entityData.get(LAST_MOVE_TICK)) {
            if (!level().isClientSide) {
                discard();
                if (expiryAction != null) expiryAction.accept(position());
            }
            return;
        }

        long age = now - entityData.get(FIRST_MOVE_TICK);
        if (trajectory == null || age <= 0) return;
        Vec3 start = position();
        Vec3 end = trajectory.at(age);
        Vec3 nextVelocity = trajectory.at(age + 1).subtract(end);
        if (level().isClientSide) {
            moveAlongTrajectory(end, nextVelocity);
            return;
        }
        var wall = passesWalls ? null : level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this));
        if (wall != null && wall.getType() != HitResult.Type.MISS) end = wall.getLocation();

        double radius = shape().hitRadius();
        var bounds = getBoundingBox().expandTowards(end.subtract(start)).inflate(1);
        Vec3 nearestHit = end;
        LivingEntity nearestTarget = null;
        double nearestDistance = Double.POSITIVE_INFINITY;
        List<EntityHitResult> piercingHits = null;
        for (var target : level().getEntitiesOfClass(LivingEntity.class, bounds, this::canHitEntity)) {
            var hitBox = target instanceof Player player ? DanmakuGraze.hitBox(player, radius)
                    : target.getBoundingBox().inflate(radius);
            var impact = hitBox.clip(start, end).orElse(null);
            if (impact == null) continue;
            if (piercedEntities != null) {
                if (piercingHits == null) piercingHits = new ArrayList<>();
                piercingHits.add(new EntityHitResult(target, impact));
                continue;
            }
            double distance = start.distanceToSqr(impact);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearestHit = impact;
                nearestTarget = target;
            }
        }

        if (piercingHits != null) {
            piercingHits.sort(Comparator.comparingDouble(hit -> start.distanceToSqr(hit.getLocation())));
            for (EntityHitResult hit : piercingHits) {
                if (!canHitEntity(hit.getEntity())) continue;
                onHit(hit);
                if (isRemoved()) return;
                piercedEntities.add(hit.getEntity().getId());
            }
        }

        if (nearestTarget != null) {
            onHit(new EntityHitResult(nearestTarget, nearestHit));
            if (isRemoved()) return;
        }

        graze(start, nearestHit, radius);
        if (nearestTarget != null) {
            discard();
            return;
        }

        if (wall != null && wall.getType() != HitResult.Type.MISS) {
            setPos(end);
            onHit(wall);
            discard();
        } else {
            moveAlongTrajectory(end, nextVelocity);
        }
    }

    private void graze(Vec3 start, Vec3 end, double radius) {
        if (start.distanceToSqr(end) < 1.0E-8 || !(level() instanceof ServerLevel server)) return;
        var players = DanmakuGrazePlayers.in(server);
        if (players.isEmpty()) return;
        var bounds = new AABB(start, end).inflate(radius);
        for (var entry : players) {
            if (!entry.nearby().intersects(bounds)) continue;
            ServerPlayer player = entry.player();
            if (lastGraze != null && tickCount - lastGraze.getOrDefault(player.getId(), -20) < 20) continue;
            if (!canHitEntity(player) || !DanmakuGraze.isGraze(player, start, end, radius)) continue;
            if (lastGraze == null) lastGraze = new HashMap<>();
            lastGraze.put(player.getId(), tickCount);
            DanmakuGraze.record(player);
        }
    }

    private void moveAlongTrajectory(Vec3 end, Vec3 velocity) {
        setPos(end);
        setDeltaMovement(velocity);
        updateHeading(velocity);
    }

    private void updateHeading(Vec3 velocity) {
        if (velocity.lengthSqr() < 1.0E-8) return;
        setYRot((float) Math.toDegrees(Math.atan2(-velocity.x, velocity.z)));
        setXRot((float) Math.toDegrees(Math.atan2(-velocity.y, velocity.horizontalDistance())));
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        var owner = getOwner();
        if (!(entity instanceof LivingEntity target) || entity == owner || !super.canHitEntity(entity)
                || !CharacterTargets.canHit(owner, target)) return false;
        if (owner instanceof Player source && entity instanceof Player player && !source.canHarmPlayer(player)) {
            return false;
        }
        return piercedEntities == null || !piercedEntities.contains(entity.getId());
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        var owner = getOwner();
        if (hit.getEntity() instanceof LivingEntity target && DanmakuDamage.tryHit(target, this, owner, damage)) {
            if (owner instanceof RumiaEntity rumia) rumia.onDanmakuHit(target, color());
            if (owner instanceof CirnoEntity cirno) cirno.onDanmakuHit(target);
            if (owner instanceof FairyAndMystiaEntity character) character.onDanmakuHit(target);
        }
    }

    public DanmakuShape shape() {
        return DanmakuShape.byId(entityData.get(APPEARANCE) / 16);
    }

    public DyeColor color() {
        return DyeColor.byId(entityData.get(APPEARANCE) % 16);
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == EntityEvent.POOF) DanmakuPoof.ball(this);
        else super.handleEntityEvent(event);
    }
}
