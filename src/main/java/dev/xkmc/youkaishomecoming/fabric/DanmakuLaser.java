package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

public final class DanmakuLaser extends Projectile {
    private static final EntityDataAccessor<Integer> VARIANT =
            SynchedEntityData.defineId(DanmakuLaser.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> DIRECTION =
            SynchedEntityData.defineId(DanmakuLaser.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Long> START_TICK =
            SynchedEntityData.defineId(DanmakuLaser.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> OWNER_ID =
            SynchedEntityData.defineId(DanmakuLaser.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ITEM_DURATION =
            SynchedEntityData.defineId(DanmakuLaser.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<CompoundTag> PENCIL_ORIGIN =
            SynchedEntityData.defineId(DanmakuLaser.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<CompoundTag> CREATURE_BEAM =
            SynchedEntityData.defineId(DanmakuLaser.class, EntityDataSerializers.COMPOUND_TAG);
    private static final double PENCIL_LENGTH = 8.0 / 1.75;

    enum Kind {
        BEAM(20, 40, 100, 20), PENCIL(1, 5, 100, 1), KOISHI(5, 15, 40, 10),
        MARISA(20, 21, 1, 1), YUKARI(20, 40, 100, 20), CLOWNPIECE(10, 20, 60, 10), CREATURE(10, 20, 40, 10);

        private static final Kind[] VALUES = values();
        final int prepare;
        final int charge;
        final int active;
        final int fade;

        Kind(int prepare, int charge, int active, int fade) {
            this.prepare = prepare;
            this.charge = charge;
            this.active = active;
            this.fade = fade;
        }
    }

    private Map<Integer, Long> lastGraze;
    private Vec3 pencilOrigin = Vec3.ZERO;
    private int beamPrepare, beamCharge, beamActive, beamFade;
    private double beamLength;
    private boolean beamAttached;

    public DanmakuLaser(EntityType<? extends DanmakuLaser> type, Level level) {
        super(type, level);
        noCulling = true;
        setNoGravity(true);
    }

    public static boolean shoot(ServerLevel level, LivingEntity owner, Vec3 origin, Vec3 direction,
                                boolean pencil, DyeColor color) {
        return shoot(level, owner, origin, direction, pencil ? Kind.PENCIL : Kind.BEAM, color);
    }

    static boolean shoot(ServerLevel level, LivingEntity owner, Vec3 origin, Vec3 direction,
                         Kind kind, DyeColor color) {
        DanmakuLaser laser = new DanmakuLaser(YoukaisHomecoming.LASER, level);
        laser.setOwner(owner);
        laser.entityData.set(OWNER_ID, owner.getId());
        laser.setPos(origin);
        laser.setOldPosAndRot();
        laser.entityData.set(VARIANT, kind.ordinal() * 16 + color.getId());
        laser.entityData.set(DIRECTION, direction.normalize().toVector3f());
        laser.entityData.set(START_TICK, level.getGameTime());
        if (kind == Kind.BEAM || kind == Kind.PENCIL) {
            laser.entityData.set(ITEM_DURATION, HomecomingConfig.laserDuration());
        }
        if (kind == Kind.PENCIL) {
            var position = new CompoundTag();
            position.putDouble("x", origin.x);
            position.putDouble("y", origin.y);
            position.putDouble("z", origin.z);
            laser.entityData.set(PENCIL_ORIGIN, position);
        }
        return level.addFreshEntity(laser);
    }

    static boolean shootCreatureBeam(ServerLevel level, LivingEntity owner, Vec3 origin, Vec3 direction, DyeColor color,
                                     double length, int prepare, int charge, int active, int fade, boolean attached) {
        var laser = new DanmakuLaser(YoukaisHomecoming.LASER, level);
        laser.setOwner(owner);
        laser.entityData.set(OWNER_ID, owner.getId());
        laser.setPos(origin);
        laser.setOldPosAndRot();
        laser.entityData.set(VARIANT, Kind.CREATURE.ordinal() * 16 + color.getId());
        laser.entityData.set(DIRECTION, direction.normalize().toVector3f());
        laser.entityData.set(START_TICK, level.getGameTime());
        var properties = new CompoundTag();
        properties.putDouble("Length", length);
        properties.putInt("Prepare", prepare);
        properties.putInt("Charge", prepare + charge);
        properties.putInt("Active", active);
        properties.putInt("Fade", fade);
        properties.putBoolean("Attached", attached);
        laser.entityData.set(CREATURE_BEAM, properties);
        return level.addFreshEntity(laser);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(VARIANT, DyeColor.WHITE.getId());
        builder.define(DIRECTION, new Vector3f(0, 0, 1));
        builder.define(START_TICK, 0L);
        builder.define(OWNER_ID, 0);
        builder.define(ITEM_DURATION, 100);
        builder.define(PENCIL_ORIGIN, new CompoundTag());
        builder.define(CREATURE_BEAM, new CompoundTag());
    }

    @Override
    public Entity getOwner() {
        return level().isClientSide ? level().getEntity(entityData.get(OWNER_ID)) : super.getOwner();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key == PENCIL_ORIGIN) {
            var position = entityData.get(PENCIL_ORIGIN);
            pencilOrigin = new Vec3(position.getDouble("x"), position.getDouble("y"), position.getDouble("z"));
        } else if (key == CREATURE_BEAM) {
            var properties = entityData.get(CREATURE_BEAM);
            beamLength = properties.getDouble("Length");
            beamPrepare = properties.getInt("Prepare");
            beamCharge = properties.getInt("Charge");
            beamActive = properties.getInt("Active");
            beamFade = properties.getInt("Fade");
            beamAttached = properties.getBoolean("Attached");
        }
    }

    public DyeColor color() {
        return DyeColor.byId(entityData.get(VARIANT) % 16);
    }

    public boolean pencil() {
        return kind() == Kind.PENCIL;
    }

    public Vec3 direction() {
        return new Vec3(entityData.get(DIRECTION));
    }

    private long age() {
        return Math.max(0, level().getGameTime() - entityData.get(START_TICK));
    }

    private Kind kind() {
        return Kind.VALUES[entityData.get(VARIANT) / 16];
    }

    private int end() {
        Kind kind = kind();
        if (kind == Kind.CREATURE) return beamCharge + beamActive;
        return kind.charge + (kind == Kind.BEAM || kind == Kind.PENCIL ? entityData.get(ITEM_DURATION) : kind.active);
    }

    private float load(float partialTick) {
        float age = age() + partialTick;
        Kind kind = kind();
        int end = end();
        int prepare = kind == Kind.CREATURE ? beamPrepare : kind.prepare;
        int charge = kind == Kind.CREATURE ? beamCharge : kind.charge;
        int fade = kind == Kind.CREATURE ? beamFade : kind.fade;
        if (age < prepare) return 0.1F;
        if (age < charge) return 0.1F + 0.9F * (age - prepare) / (charge - prepare);
        if (age < end) return 1;
        if (age >= end + fade) return 0;
        return 1 - 0.9F * (age - end) / fade;
    }

    public float opening(float partialTick) {
        return pencil() ? 1 : load(partialTick);
    }

    public boolean visible(float partialTick) {
        return age() >= 2 && load(partialTick) > 0;
    }

    public double renderLength(float partialTick) {
        return pencil() ? PENCIL_LENGTH * load(partialTick) : endpoint(partialTick).distanceTo(position());
    }

    Vec3 poofEndpoint() {
        return position().add(direction().scale(viewLength()));
    }

    public Vec3 endpoint(float partialTick) {
        Vec3 start = position();
        Vec3 direction = direction();
        double length = viewLength();
        return passesWalls() ? start.add(direction.scale(length)) : clippedEndpoint(start, direction, length);
    }

    private double viewLength() {
        return switch (kind()) {
            case PENCIL -> PENCIL_LENGTH;
            case MARISA, YUKARI -> 80;
            case CLOWNPIECE -> 60;
            case CREATURE -> beamLength;
            default -> 40;
        };
    }

    private boolean followsOwner() {
        Kind kind = kind();
        return kind == Kind.KOISHI || kind == Kind.MARISA || kind == Kind.CREATURE && beamAttached;
    }

    private boolean passesWalls() {
        return kind() != Kind.BEAM && kind() != Kind.PENCIL;
    }

    private Vec3 clippedEndpoint(Vec3 start, Vec3 direction, double reach) {
        return level().clip(new ClipContext(start, start.add(direction.scale(reach)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
    }

    @Override
    public void tick() {
        super.tick();
        long age = age();
        Kind kind = kind();
        if (age > end() + (kind == Kind.CREATURE ? beamFade : kind.fade)) {
            if (!level().isClientSide) discard();
            return;
        }

        if (followsOwner() && getOwner() instanceof LivingEntity caster && caster.isAlive()) {
            setPos(CharacterSpellItem.center(caster));
            if (kind == Kind.MARISA) entityData.set(DIRECTION, caster.getViewVector(1).toVector3f());
        }

        if (pencil()) {
            // Four setup ticks at (1.75 - 1) / 2 * 2 blocks/tick, then two blocks/tick.
            double distance = Math.clamp(age - kind.prepare, 0, 4) * 0.75 + Math.max(0, age - kind.charge) * 2;
            if (age > 0) setPos(pencilOrigin.add(direction().scale(distance)));
        }
        // Master Spark enables damage for one tick after its charge.
        int lastDamageTick = kind == Kind.MARISA ? end() : end() - 1;
        boolean active = kind == Kind.CREATURE ? age >= beamCharge && age < end() : age > kind.charge && age <= lastDamageTick;
        if (!(level() instanceof ServerLevel server) || !active) return;

        var owner = getOwner();
        if (owner == null) {
            discard();
            return;
        }
        Vec3 start = position();
        Vec3 end = endpoint(0);
        for (var target : level().getEntitiesOfClass(LivingEntity.class, new AABB(start, end).inflate(0.25),
                entity -> entity != owner && entity.canBeHitByProjectile() && !owner.isAlliedTo(entity))) {
            if (!CharacterTargets.canHit(owner, target)) continue;
            if (owner instanceof Player caster && target instanceof Player player && !caster.canHarmPlayer(player)) continue;
            var hitBox = target instanceof Player player ? DanmakuGraze.hitBox(player, 0.1) : target.getBoundingBox().inflate(0.1);
            if (!DanmakuGraze.intersects(hitBox, start, end)) continue;
            DanmakuDamage.tryHit(target, this, owner, 4);
            if (isRemoved()) return;
        }
        graze(server, owner, start, end);
    }

    private void graze(ServerLevel level, Entity owner, Vec3 start, Vec3 end) {
        long now = level.getGameTime();
        var players = DanmakuGrazePlayers.in(level);
        if (players.isEmpty()) return;
        var bounds = new AABB(start, end).inflate(0.1);
        for (var entry : players) {
            if (!entry.nearby().intersects(bounds)) continue;
            ServerPlayer player = entry.player();
            if (player == owner || owner.isAlliedTo(player) || !CharacterTargets.canHit(owner, player)) continue;
            if (owner instanceof Player caster && !caster.canHarmPlayer(player)) continue;
            if (lastGraze != null && now - lastGraze.getOrDefault(player.getId(), now - 5) < 5) continue;
            if (!DanmakuGraze.isGraze(player, start, end, 0.1)) continue;
            if (lastGraze == null) lastGraze = new HashMap<>();
            lastGraze.put(player.getId(), now);
            DanmakuGraze.record(player);
        }
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == EntityEvent.POOF) DanmakuPoof.line(this);
        else super.handleEntityEvent(event);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        Vec3 reach = direction().scale(viewLength());
        if (pencil()) return new AABB(position().subtract(reach.scale(0.375)), position().add(reach.scale(1.375))).inflate(0.5);
        return new AABB(position(), position().add(reach)).inflate(0.5);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        if (!level().isClientSide) super.lerpTo(x, y, z, yaw, pitch, steps);
    }
}
