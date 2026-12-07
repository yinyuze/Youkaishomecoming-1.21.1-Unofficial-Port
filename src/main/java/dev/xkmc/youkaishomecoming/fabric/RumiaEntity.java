package dev.xkmc.youkaishomecoming.fabric;

import dev.xkmc.youkaishomecoming.fabric.world.ReturnToNestGoal;
import dev.xkmc.youkaishomecoming.fabric.world.YoukaiNavigation;
import dev.xkmc.youkaishomecoming.fabric.world.YoukaiStrollGoal;
import dev.xkmc.youkaishomecoming.fabric.world.YoukaiNest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

import static dev.xkmc.youkaishomecoming.fabric.YoukaisHomecoming.id;

public final class RumiaEntity extends Monster implements YoukaiMerchant {
    private static final ResourceKey<DamageType> MELEE = ResourceKey.create(Registries.DAMAGE_TYPE, id("rumia_attack"));
    private static final EntityDataAccessor<Boolean> EX = SynchedEntityData.defineId(RumiaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> STAGE = SynchedEntityData.defineId(RumiaEntity.class, EntityDataSerializers.INT);
    private static final EntityDimensions FAINTED_DIMENSIONS = EntityDimensions.scalable(1.7F, 0.4F);
    private final YoukaiNest nest = new YoukaiNest();
    private final YoukaiNavigation movement;
    private @Nullable Player trader;
    private @Nullable MerchantOffers offers;
    private int stageTicks;
    private int chargeCooldown = 100;
    private int shotCooldown;
    private int attackCooldown;
    private int repath;
    private int noTargetTicks;
    private final YoukaiBossBar bossBar = new YoukaiBossBar(this);

    enum Stage { IDLE, PREPARING, CHARGING, FAINTED }

    public RumiaEntity(EntityType<? extends RumiaEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        movement = new YoukaiNavigation(this, (control, path) -> {
            moveControl = control;
            navigation = path;
        });
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.OpenDoorGoal(this, true) {
            @Override public boolean canUse() { return !movement.isFlying() && super.canUse(); }
        });
        goalSelector.addGoal(5, new TemptGoal(this, 1, Ingredient.of(item("flesh_chocolate_mousse")), false) {
            @Override public boolean canUse() { return canMoveNormally() && !nest.shouldReturn(RumiaEntity.this) && super.canUse(); }
            @Override public boolean canContinueToUse() { return canMoveNormally() && super.canContinueToUse(); }
        });
        goalSelector.addGoal(6, new ReturnToNestGoal(this, nest, movement, this::canMoveNormally));
        goalSelector.addGoal(7, new YoukaiStrollGoal(this, () -> canMoveNormally() && !nest.shouldReturn(this)));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        CharacterReputation.addPlayerTarget(this, targetSelector, false);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FLYING_SPEED, 0.4).add(Attributes.FOLLOW_RANGE, 48);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(EX, false).define(STAGE, Stage.IDLE.ordinal());
    }

    public boolean isEx() { return entityData.get(EX); }
    public boolean isCharged() { return stage() == Stage.PREPARING || stage() == Stage.CHARGING; }
    public boolean isBlocked() { return stage() == Stage.FAINTED; }
    private Stage stage() { return Stage.values()[entityData.get(STAGE)]; }

    @Override public EntityDimensions getDefaultDimensions(Pose pose) {
        return entityData != null && isBlocked() ? FAINTED_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (STAGE.equals(accessor)) refreshDimensions();
    }

    @Override public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossBar.add(player);
    }

    @Override public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.remove(player);
    }

    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override protected boolean shouldDespawnInPeaceful() { return false; }
    @Override public float getWalkTargetValue(BlockPos pos, LevelReader level) { return 0; }

    @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                                  @Nullable SpawnGroupData data) {
        if (reason == MobSpawnType.NATURAL || reason == MobSpawnType.STRUCTURE) {
            nest.tick(this);
            if (!hasRestriction()) nest.bind(this, GlobalPos.of(level().dimension(), blockPosition()));
        }
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        nest.tick(this);
        movement.tick();
        if (trader != null && (!trader.isAlive() || trader.distanceToSqr(this) > 64
                || !(trader.containerMenu instanceof MerchantMenu))) trader = null;
        var target = getTarget();
        if (target != null && (!target.isAlive() || !target.canBeSeenAsEnemy() || distanceToSqr(target) > 48 * 48)) {
            setTarget(null);
            target = null;
        }
        setAggressive(target != null);
        bossBar.tick(isEx() && target != null);
        if (target != null) noTargetTicks = 0;
        else if (isEx() && ++noTargetTicks >= 20 && tickCount % 20 == 0
                && !(getLastHurtByMob() instanceof Player player && player.isCreative()
                && tickCount - getLastHurtByMobTimestamp() < 100)) setHealth(getMaxHealth());
        if (chargeCooldown > 0) chargeCooldown--;
        if (attackCooldown > 0) attackCooldown--;
        if (shotCooldown > 0) shotCooldown--;
        if (updateStage(target)) return;
        movement.updateCombatFlight(trader == null ? target : null);
        if (trader != null) {
            getNavigation().stop();
            getLookControl().setLookAt(trader);
        }
        if (target == null || trader != null) {
            chargeCooldown = 100;
            return;
        }
        getLookControl().setLookAt(target, 30, 30);
        if (target instanceof Player player && isEx()) DanmakuBattle.enter(player, this);
        double distance = distanceToSqr(target);
        boolean seesTarget = getSensing().hasLineOfSight(target);
        if (seesTarget && distance < 100 && chargeCooldown == 0) {
            getNavigation().stop();
            setStage(Stage.PREPARING, 20);
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        if (seesTarget && attackCooldown == 0 && distance < 4) attack(target);
        if (seesTarget && distance < 48 * 48 && shotCooldown == 0) {
            fireFan(target);
            shotCooldown = isEx() ? 20 : 40;
        }
        if (--repath <= 0) {
            repath = 10;
            if (distance > 16 * 16 || !seesTarget) {
                getNavigation().moveTo(target, 1);
            } else getNavigation().stop();
        }
    }

    private boolean updateStage(@Nullable LivingEntity target) {
        if (stage() == Stage.IDLE) return false;
        getNavigation().stop();
        if (stage() != Stage.FAINTED && (target == null || !target.isAlive())) {
            finishCharge(100);
            return true;
        }
        if (--stageTicks <= 0) {
            if (stage() == Stage.PREPARING && target != null) {
                movement.walk();
                setNoGravity(true);
                setStage(Stage.CHARGING, 60);
                setDeltaMovement(aim(target).scale(2));
            } else finishCharge(stage() == Stage.FAINTED ? 200 : 100);
        } else if (stage() == Stage.CHARGING && target != null && distanceToSqr(target) < 9 && attackCooldown == 0) {
            attack(target);
        }
        return true;
    }

    private void attack(LivingEntity target) {
        attackCooldown = 20;
        var damage = new DamageSource(registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(MELEE), this);
        swing(InteractionHand.MAIN_HAND);
        if (target.hurt(damage, (float) getAttributeValue(Attributes.ATTACK_DAMAGE)) && stage() == Stage.CHARGING) {
            target.setDeltaMovement(getDeltaMovement().normalize().scale(3).multiply(1, 0, 1).add(0, 0.4, 0));
            target.hasImpulse = true;
            finishCharge(100);
        }
    }

    public void onShieldBlock() {
        if (stage() != Stage.CHARGING) return;
        setDeltaMovement(getDeltaMovement().scale(-0.5));
        movement.walk();
        setNoGravity(false);
        setStage(Stage.FAINTED, isEx() ? 50 : 100);
    }

    void onDanmakuHit(LivingEntity target, DyeColor color) {
        if (target != getTarget()) return;
        if (color == DyeColor.BLACK) target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1), this);
        if (isEx() || color != DyeColor.BLACK) heal(getMaxHealth() * HomecomingConfig.danmakuHealOnHitTarget());
    }

    private void finishCharge(int cooldown) {
        setDeltaMovement(Vec3.ZERO);
        movement.walk();
        setNoGravity(false);
        chargeCooldown = cooldown;
        setStage(Stage.IDLE, 0);
    }

    private void setStage(Stage stage, int time) {
        entityData.set(STAGE, stage.ordinal());
        stageTicks = time;
        var attack = getAttribute(Attributes.ATTACK_DAMAGE);
        if (isCharged()) attack.addOrUpdateTransientModifier(new AttributeModifier(id("rumia_charge_attack"), 34, AttributeModifier.Operation.ADD_VALUE));
        else attack.removeModifier(id("rumia_charge_attack"));
    }

    private boolean canMoveNormally() { return stage() == Stage.IDLE && trader == null && getTarget() == null; }

    @Override public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypeTags.IS_FALL) || source.getEntity() instanceof RumiaEntity || super.isInvulnerableTo(source);
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && !isInvulnerableTo(source) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            boolean alreadyEx = isEx();
            if (!alreadyEx && amount >= getMaxHealth() && HomecomingConfig.exRumiaConversion()) setEx(true, true);
            amount = Math.min(amount, getMaxHealth() / (alreadyEx ? 20 : 5));
        }
        return super.hurt(source, amount);
    }

    @Override protected void actuallyHurt(DamageSource source, float amount) {
        if (amount >= 2 && source.getEntity() instanceof LivingEntity attacker) {
            if (isBlocked()) stageTicks = stageTicks / 2 + 1;
            else if (stage() != Stage.CHARGING) retaliate(attacker);
            if (attacker instanceof Player player && isEx()) DanmakuBattle.enter(player, this);
        }
        super.actuallyHurt(source, amount);
    }

    @Override public boolean fireImmune() { return entityData != null && isEx() || super.fireImmune(); }

    @Override public boolean canBeAffected(MobEffectInstance effect) { return !isEx() && super.canBeAffected(effect); }

    @Override public void knockback(double amount, double x, double z) {
        if (!isCharged()) super.knockback(amount, x, z);
    }

    private void setEx(boolean ex, boolean heal) {
        entityData.set(EX, ex);
        var health = getAttribute(Attributes.MAX_HEALTH);
        var attack = getAttribute(Attributes.ATTACK_DAMAGE);
        if (ex) {
            health.addOrUpdateTransientModifier(new AttributeModifier(id("ex_rumia"), 4, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            attack.addOrUpdateTransientModifier(new AttributeModifier(id("ex_rumia"), 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        } else {
            health.removeModifier(id("ex_rumia"));
            attack.removeModifier(id("ex_rumia"));
        }
        if (heal) setHealth(getMaxHealth());
    }

    private Vec3 aim(LivingEntity target) {
        return target.position().add(0, target.getBbHeight() / 2, 0)
                .subtract(position().add(0, getBbHeight() / 2, 0)).normalize();
    }

    private void retaliate(LivingEntity target) {
        var direction = aim(target);
        var orientation = DanmakuOrientation.of(direction);
        int count = isEx() ? 24 : 12;
        for (int shot = 0; shot < count; shot++) {
            fire(orientation.rotate(360.0 * shot / count, 0).scale(0.8), DyeColor.RED, 40);
        }
    }

    private void fireFan(LivingEntity target) {
        var orientation = DanmakuOrientation.of(aim(target));
        int rounds = isEx() ? 5 : 3;
        int sign = random.nextBoolean() ? 3 : -3;
        for (int i = 0; i < rounds; i++) {
            float speed = 0.64F + 0.08F * i;
            int angle = sign * (rounds - i - 2);
            for (int side = -1; side <= 1; side++) {
                var velocity = orientation.rotate(angle + side * 12, 0).scale(speed);
                fire(velocity, side == 0 ? DyeColor.BLACK : DyeColor.RED, (int) (48 / speed));
            }
        }
    }

    private void fire(Vec3 velocity, DyeColor color, int lifetime) {
        if (level() instanceof ServerLevel server) DanmakuBullet.shoot(server, this, getEyePosition(), velocity,
                Vec3.ZERO, lifetime, (float) getAttributeValue(Attributes.ATTACK_DAMAGE), DanmakuShape.CIRCLE, color, true, false);
    }

    @Override protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isAggressive() || getTarget() != null || CharacterReputation.state(player, getType()).hostile()
                || !player.hasEffect(DanmakuGraze.YOUKAIFIED)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server && trader == null && !getOffers().isEmpty()) {
            setTradingPlayer(server);
            openTradingScreen(server, getDisplayName(), 0);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override public @Nullable Player getTradingPlayer() { return trader; }
    @Override public void setTradingPlayer(@Nullable Player player) { trader = player; }
    @Override public boolean isClientSide() { return level().isClientSide; }
    @Override public void overrideOffers(MerchantOffers offers) { this.offers = offers; }

    @Override public MerchantOffers getOffers() {
        if (offers != null) return offers;
        offers = new MerchantOffers();
        offers.add(offer("cooked_flesh", 1, item("flesh").getDefaultInstance()));
        for (var shape : new DanmakuShape[]{DanmakuShape.CIRCLE, DanmakuShape.BALL, DanmakuShape.BUTTERFLY, DanmakuShape.SPARK}) {
            offers.add(offer("flesh_chocolate_mousse", 4, new ItemStack(DanmakuItem.get(shape, DyeColor.RED), 8)));
        }
        offers.add(offer("flesh_chocolate_mousse", 32, new ItemStack(LaserItem.get(false, DyeColor.RED), 8)));
        return offers;
    }

    private static MerchantOffer offer(String ingredient, int count, ItemStack result) {
        return new MerchantOffer(new ItemCost(item(ingredient), count), Optional.empty(), result, 64, 0, 0);
    }

    private static net.minecraft.world.item.Item item(String path) { return BuiltInRegistries.ITEM.get(id(path)); }

    @Override protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (isEx() && DanmakuDamage.isDanmaku(source) && HomecomingConfig.rumiaHairbandDrop()) {
            var stack = CharacterContent.RUMIA_HAIRBAND.getDefaultInstance();
            stack.setDamageValue(stack.getMaxDamage() - 1);
            spawnAtLocation(stack);
        }
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        nest.save(tag);
        tag.putBoolean("Ex", isEx());
        tag.putInt("ChargeStage", stage().ordinal());
        tag.putInt("ChargeTime", stageTicks);
        tag.putInt("ChargeCooldown", chargeCooldown);
        if (offers != null) MerchantOffers.CODEC.encodeStart(registryAccess().createSerializationContext(NbtOps.INSTANCE), offers)
                .result().ifPresent(value -> tag.put("Offers", value));
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        // Restore the max-health modifier before vanilla reads a saved boss health value.
        // POWERED was the third bit in the NeoForge youkai flags.
        boolean ex = tag.contains("Ex") ? tag.getBoolean("Ex") : (tag.getInt("youkai_flags") & (1 << 2)) != 0;
        setEx(ex, false);
        super.readAdditionalSaveData(tag);
        nest.load(this, tag);
        int stage = Math.clamp(tag.getInt("ChargeStage"), 0, Stage.values().length - 1);
        setStage(Stage.values()[stage], Math.max(0, tag.getInt("ChargeTime")));
        setNoGravity(stage() == Stage.CHARGING);
        chargeCooldown = tag.contains("ChargeCooldown") ? Math.max(0, tag.getInt("ChargeCooldown")) : 100;
        if (tag.contains("Offers")) MerchantOffers.CODEC.parse(registryAccess().createSerializationContext(NbtOps.INSTANCE), tag.get("Offers"))
                .result().ifPresent(this::overrideOffers);
    }
}
