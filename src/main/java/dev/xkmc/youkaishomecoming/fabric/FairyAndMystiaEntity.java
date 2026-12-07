package dev.xkmc.youkaishomecoming.fabric;

import dev.xkmc.youkaishomecoming.fabric.world.YoukaiNavigation;
import dev.xkmc.youkaishomecoming.fabric.world.YoukaiStrollGoal;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class FairyAndMystiaEntity extends Monster {
    private static final DyeColor[] SUNNY_COLORS = {DyeColor.YELLOW, DyeColor.ORANGE, DyeColor.RED};

    public enum Character { SUNNY, LUNA, STAR, MYSTIA }

    private final Character character;
    private final YoukaiNavigation movement;
    private final List<ShootingStar> stars = new ArrayList<>();
    private @Nullable CharacterSpellItem.Cast mystiaCast;
    private int battleTicks;
    private int repath;

    FairyAndMystiaEntity(EntityType<? extends FairyAndMystiaEntity> type, Level level, Character character) {
        super(type, level);
        this.character = character;
        setPersistenceRequired();
        movement = new YoukaiNavigation(this, (control, path) -> {
            moveControl = control;
            navigation = path;
        });
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(5, new YoukaiStrollGoal(this, () -> getTarget() == null));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        CharacterReputation.addPlayerTarget(this, targetSelector, character != Character.MYSTIA);
    }

    static AttributeSupplier.Builder attributes(Character character) {
        boolean mystia = character == Character.MYSTIA;
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, mystia ? 60 : 20)
                .add(Attributes.ATTACK_DAMAGE, mystia ? 8 : 6).add(Attributes.FOLLOW_RANGE, 128)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FLYING_SPEED, 0.4);
    }

    public Character character() { return character; }

    @Override protected boolean shouldDespawnInPeaceful() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }

    @Override public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypeTags.IS_FALL) || super.isInvulnerableTo(source);
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) amount = Math.min(amount, getMaxHealth() / 5);
        return super.hurt(source, amount);
    }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        movement.tick();
        var target = getTarget();
        if (target != null && (!target.isAlive() || distanceToSqr(target) > 128 * 128)) {
            setTarget(null);
            target = null;
        }
        movement.updateCombatFlight(target);
        setAggressive(target != null);
        if (target == null) {
            battleTicks = 0;
            stars.clear();
            mystiaCast = null;
            return;
        }
        getLookControl().setLookAt(target, 30, 30);
        var level = (ServerLevel) level();
        var origin = CharacterSpellItem.center(this);
        var aim = CharacterSpellItem.center(target).subtract(origin).normalize();
        int age = battleTicks++;
        if (character == Character.MYSTIA) {
            if (age % 40 == 0) mystiaCast = MystiaSpellItem.castFromMob(level, this, target, age / 40 % 2 * 2 - 1);
            if (mystiaCast != null && mystiaCast.tick()) mystiaCast = null;
        } else {
            if (age % 10 == 0) fairyVolley(level, origin, DanmakuOrientation.of(aim), age / 10);
            stars.removeIf(star -> star.tick(level));
        }
        if (--repath <= 0) {
            repath = 10;
            if (!getSensing().hasLineOfSight(target) || distanceToSqr(target) > 16 * 16) {
                getNavigation().moveTo(target, 1);
            } else getNavigation().stop();
        }
    }

    private void fairyVolley(ServerLevel level, Vec3 origin, DanmakuOrientation orientation, int wave) {
        switch (character) {
            case SUNNY -> {
                int phase = wave % 3;
                double rotation = random.nextDouble() * 360;
                for (int shot = 0; shot < 40; shot++)
                    fire(level, origin, orientation.rotate(shot * 9 + rotation, 0).scale(0.5 + phase * 0.2),
                            DanmakuShape.BALL, SUNNY_COLORS[phase], 80);
            }
            case LUNA -> {
                if (wave % 6 >= 4) return;
                int offset = random.nextInt(120);
                for (int shot = 0; shot < 120; shot++) {
                    if ((shot / 4) % 2 != 0)
                        fire(level, origin, orientation.rotate((shot + offset) * 3, 0).scale(0.8),
                                DanmakuShape.BALL, DyeColor.YELLOW, 40);
                }
            }
            case STAR -> {
                if (wave % 6 >= 4) return;
                stars.add(new ShootingStar(origin, orientation.rotate(random.nextGaussian() * 20, random.nextGaussian() * 5)));
            }
            case MYSTIA -> { }
        }
    }

    private void fire(ServerLevel level, Vec3 origin, Vec3 velocity, DanmakuShape shape, DyeColor color, int lifetime) {
        DanmakuBullet.shoot(level, this, origin, velocity, Vec3.ZERO, lifetime, shape.damage, shape, color, true, false);
    }

    void onDanmakuHit(LivingEntity target) {
        if (target == getTarget()) heal(getMaxHealth() * HomecomingConfig.danmakuHealOnHitTarget());
    }

    private final class ShootingStar {
        private final Vec3 origin;
        private final Vec3 direction;
        private final DanmakuOrientation crossSection;
        private int age;

        private ShootingStar(Vec3 origin, Vec3 direction) {
            this.origin = origin;
            this.direction = direction;
            var orientation = DanmakuOrientation.of(direction);
            crossSection = new DanmakuOrientation(orientation.up(), orientation.forward(), orientation.side());
        }

        boolean tick(ServerLevel level) {
            if (age == 0) fire(level, origin, direction.scale(0.8), DanmakuShape.MENTOS, DyeColor.RED, 60);
            if (age >= 2) {
                var position = origin.add(direction.scale(0.8 * age - 0.4));
                for (int spark = 0; spark < 2; spark++)
                    fire(level, position, crossSection.rotate(random.nextDouble() * 360, random.nextGaussian() * 10).scale(0.4),
                            DanmakuShape.SPARK, DyeColor.BLUE, 80);
            }
            return ++age > 60;
        }
    }
}
