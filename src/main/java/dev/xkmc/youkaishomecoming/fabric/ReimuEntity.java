package dev.xkmc.youkaishomecoming.fabric;

import dev.xkmc.youkaishomecoming.fabric.world.ReturnToNestGoal;
import dev.xkmc.youkaishomecoming.fabric.world.YoukaiNavigation;
import dev.xkmc.youkaishomecoming.fabric.world.YoukaiStrollGoal;
import dev.xkmc.youkaishomecoming.fabric.world.YoukaiNest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

public final class ReimuEntity extends Monster {
    private final YoukaiNest shrine = new YoukaiNest("hakurei_shrine");
    private final YoukaiNavigation movement;
    private final ReimuCombatSpell spell = new ReimuCombatSpell(this);
    private int feedCooldown;
    private int meleeCooldown;
    private int repath;
    private int lastDamageTick = -100;
    private int noTargetTicks;
    private int absentSeconds;
    private final YoukaiBossBar bossBar = new YoukaiBossBar(this);

    public ReimuEntity(EntityType<? extends ReimuEntity> type, Level level) {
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
        goalSelector.addGoal(4, new ReturnToNestGoal(this, shrine, movement, () -> getTarget() == null));
        goalSelector.addGoal(5, new YoukaiStrollGoal(this, () -> getTarget() == null && !shrine.shouldReturn(this)));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, 20, true, false, ReimuEntity::isPrey));
        CharacterReputation.addPlayerTarget(this, targetSelector, false);
    }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 200).add(Attributes.ATTACK_DAMAGE, 10)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FLYING_SPEED, 0.4).add(Attributes.FOLLOW_RANGE, 128);
    }

    static boolean isPrey(LivingEntity target) {
        return target.getType().is(EntityTypeTags.RAIDERS)
                || target instanceof Mob mob && (mob.getTarget() instanceof Villager || mob.getLastHurtMob() instanceof Villager);
    }

    @Override protected boolean shouldDespawnInPeaceful() { return false; }
    @Override public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossBar.add(player);
    }

    @Override public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.remove(player);
    }

    @Override public boolean removeWhenFarAway(double distance) { return false; }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        shrine.tick(this);
        movement.tick();
        if (feedCooldown > 0) feedCooldown--;
        if (meleeCooldown > 0) meleeCooldown--;
        var target = getTarget();
        if (target != null && (!target.isAlive() || distanceToSqr(target) > 128 * 128)) {
            setTarget(null);
            target = null;
        }
        movement.updateCombatFlight(target);
        setAggressive(target != null);
        bossBar.tick(target != null);
        if (target == null) {
            spell.clearShots();
            if (++noTargetTicks >= 20 && tickCount % 20 == 0
                    && !(getLastHurtByMob() instanceof Player player && player.isCreative()
                    && tickCount - getLastHurtByMobTimestamp() < 100)) setHealth(getMaxHealth());
            if (!hasRestriction()) absentSeconds = ReimuResponse.tickMaidenAbsence(this, noTargetTicks, absentSeconds);
            return;
        }
        noTargetTicks = 0;
        absentSeconds = 0;
        if (target instanceof Player player) DanmakuBattle.enter(player, this);
        getLookControl().setLookAt(target, 30, 30);
        boolean visible = getSensing().hasLineOfSight(target);
        double distance = distanceToSqr(target);
        if (isPrey(target) && visible && meleeCooldown == 0 && isWithinMeleeAttackRange(target)) {
            swing(InteractionHand.MAIN_HAND);
            doHurtTarget(target);
            meleeCooldown = 20;
        }
        spell.tick((ServerLevel) level(), target);
        if (--repath <= 0) {
            repath = 10;
            if (!visible || distance > 12 * 12) {
                getNavigation().moveTo(target, 1);
            } else getNavigation().stop();
        }
    }

    @Override public boolean fireImmune() { return true; }

    @Override public boolean canBeAffected(MobEffectInstance effect) { return false; }

    @Override public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypeTags.IS_FALL) || super.isInvulnerableTo(source);
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.GENERIC_KILL) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY))
            return super.hurt(source, amount);
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == this
                || attacker.getType() == EntityType.ENDER_DRAGON) return false;
        boolean danmaku = DanmakuDamage.isDanmaku(source);
        int interval = attacker instanceof Player player && player.isCreative() ? 10
                : danmaku ? 20 : source.is(DamageTypeTags.BYPASSES_COOLDOWN) ? 40 : 80;
        if (HomecomingConfig.enableExtraCoolDown() && tickCount - lastDamageTick < interval) return false;
        float damage = Math.min(amount, getMaxHealth() / 20);
        if (!danmaku) damage /= 5;
        if (!super.hurt(source, damage)) return false;
        lastDamageTick = tickCount;
        spell.hurt(attacker);
        return true;
    }

    @Override protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (getTarget() != null || isAggressive() || feedCooldown > 0 || CharacterReputation.state(player, getType()).hostile()) return InteractionResult.PASS;
        var stack = player.getItemInHand(hand);
        var food = stack.get(DataComponents.FOOD);
        if (food != null && FleshFoods.isFlesh(stack)) {
            if (!level().isClientSide && !player.isCreative() && !player.isSpectator()) setTarget(player);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (food == null || food.effects().stream().anyMatch(effect -> effect.effect().is(MobEffects.POISON)
                || effect.effect().is(MobEffects.WITHER))) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server) {
            CharacterReputation.feed(server, getType(), stack, food);
            if (ReimuFeeding.fed(server, stack)) {
                server.serverLevel().sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight() * 0.65, getZ(),
                        7, getBbWidth() * 0.5, 0.25, getBbWidth() * 0.5, 0.02);
            }
            var remainder = stack.getItem().getCraftingRemainingItem();
            playSound(stack.getUseAnimation() == UseAnim.DRINK ? stack.getDrinkingSound() : stack.getEatingSound());
            stack.shrink(1);
            if (remainder != null) server.getInventory().placeItemBackInInventory(remainder.getDefaultInstance());
            feedCooldown = food.nutrition() * 100;
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        shrine.save(tag);
        tag.putInt("FeedCooldown", feedCooldown);
        tag.putBoolean("ReimuBorder", spell.hasBorder());
        tag.putBoolean("ReimuAbyss", spell.isAbyss());
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        shrine.load(this, tag);
        feedCooldown = Math.max(0, tag.getInt("FeedCooldown"));
        spell.loadPhase(tag.getBoolean("ReimuBorder"), tag.getBoolean("ReimuAbyss"));
    }
}
