package dev.xkmc.youkaishomecoming.fabric;

import dev.xkmc.youkaishomecoming.fabric.world.YoukaiNavigation;
import dev.xkmc.youkaishomecoming.fabric.world.YoukaiStrollGoal;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class YoukaiBossEntity extends Monster {
    public enum Character { YUKARI, SANAE, KOISHI, REMILIA, MARISA }

    private final Character character;
    private final YoukaiNavigation movement;
    private final YoukaiBossBar bossBar = new YoukaiBossBar(this);
    private final YoukaiBossSpell spell;
    private int noTargetTicks;
    private int absentSeconds;
    private int damageTick = -100;
    private int repath;

    YoukaiBossEntity(EntityType<? extends YoukaiBossEntity> type, Level level, Character character) {
        super(type, level);
        this.character = character;
        spell = switch (character) {
            case YUKARI -> new YukariCombatSpell(this);
            case SANAE -> new SanaeCombatSpell(this);
            case KOISHI -> new KoishiCombatSpell(this);
            case REMILIA -> new RemiliaCombatSpell(this);
            case MARISA -> new MarisaCombatSpell(this);
        };
        setPersistenceRequired();
        movement = new YoukaiNavigation(this, (control, path) -> {
            moveControl = control;
            navigation = path;
        });
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(5, new YoukaiStrollGoal(this, () -> getTarget() == null));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override public boolean canUse() { return !ignores(getLastHurtByMob()) && super.canUse(); }
        });
        if (character == Character.MARISA || character == Character.SANAE)
            targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, 20, true, false, ReimuEntity::isPrey));
        CharacterReputation.addPlayerTarget(this, targetSelector, false);
    }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 200)
                .add(Attributes.ATTACK_DAMAGE, 10).add(Attributes.FOLLOW_RANGE, 128)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FLYING_SPEED, 0.4);
    }

    public Character character() { return character; }

    boolean ignores(LivingEntity target) {
        return target != null && (target.getType() == EntityType.ENDER_DRAGON || character == Character.REMILIA
                && !(target instanceof Player) && (target.getType().is(EntityTypeTags.UNDEAD) || target.getType().is(EntityTypeTags.ILLAGER)));
    }

    @Override protected boolean shouldDespawnInPeaceful() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public boolean fireImmune() { return true; }
    @Override public boolean canBeAffected(MobEffectInstance effect) { return false; }

    @Override public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bossBar.add(player);
    }

    @Override public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossBar.remove(player);
    }

    @Override public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypeTags.IS_FALL) || super.isInvulnerableTo(source);
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof LivingEntity living && ignores(living)) return false;
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        float allowed = Math.min(amount, getMaxHealth() / 20);
        if (character == Character.MARISA) {
            if (!(source.getEntity() instanceof LivingEntity)) return false;
            boolean danmaku = DanmakuDamage.isDanmaku(source);
            int cooldown = source.getEntity() instanceof Player player && player.isCreative() ? 10
                    : danmaku ? 20 : source.is(DamageTypeTags.BYPASSES_COOLDOWN) ? 40 : 80;
            if (HomecomingConfig.enableExtraCoolDown() && tickCount - damageTick < cooldown) return false;
            if (!danmaku) allowed /= 5;
        }
        if (!super.hurt(source, allowed)) return false;
        damageTick = tickCount;
        if (level() instanceof ServerLevel server && source.getEntity() instanceof LivingEntity attacker)
            spell.hurt(server, attacker);
        return true;
    }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        movement.tick();
        var target = getTarget();
        if (target != null && (!target.isAlive() || ignores(target) || distanceToSqr(target) > 128 * 128)) {
            setTarget(null);
            target = null;
        }
        movement.updateCombatFlight(target);
        setAggressive(target != null);
        bossBar.tick(target != null);
        if (target == null) {
            spell.reset();
            if (++noTargetTicks >= 20 && tickCount % 20 == 0) setHealth(getMaxHealth());
            if (character == Character.MARISA)
                absentSeconds = ReimuResponse.tickMaidenAbsence(this, noTargetTicks, absentSeconds);
            return;
        }
        noTargetTicks = 0;
        absentSeconds = 0;
        if (target instanceof Player player) DanmakuBattle.enter(player, this);
        getLookControl().setLookAt(target, 30, 30);
        spell.tick((ServerLevel) level(), target);
        if (--repath <= 0) {
            repath = 10;
            if (!getSensing().hasLineOfSight(target) || distanceToSqr(target) > 16 * 16) {
                getNavigation().moveTo(target, 1);
            } else getNavigation().stop();
        }
    }

    void onDanmakuHit(LivingEntity target) {
        if (target == getTarget()) heal(getMaxHealth() * HomecomingConfig.danmakuHealOnHitTarget());
    }
}
