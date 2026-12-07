package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class CustomDanmakuSpellItem extends CharacterSpellItem {
    private final boolean homing;

    CustomDanmakuSpellItem(Properties properties, boolean homing) {
        super(properties, homing);
        this.homing = homing;
    }

    public boolean isHoming() {
        return homing;
    }

    public CustomSpellSettings settings(ItemStack stack) {
        return stack.getOrDefault(YoukaisHomecoming.SPELL_SETTINGS, defaultSettings());
    }

    public CustomSpellSettings defaultSettings() {
        return homing ? CustomSpellSettings.HOMING : CustomSpellSettings.RING;
    }

    @Override
    protected Item ammunition(ItemStack stack) {
        CustomSpellSettings settings = settings(stack);
        return DanmakuItem.get(settings.shape(), settings.color());
    }

    @Override
    protected int ammoCost(ItemStack stack, boolean clientSide) {
        return HomecomingConfig.customSpellRules(clientSide).cost(settings(stack), homing);
    }

    @Override
    protected boolean validForCasting(ItemStack stack) {
        return HomecomingConfig.customSpellRules(false).permits(settings(stack));
    }

    @Override
    protected int cooldown(ItemStack stack) {
        return settings(stack).duration();
    }

    @Override
    protected Cast createCast(ServerLevel level, LivingEntity owner, @Nullable LivingEntity target, ItemStack stack) {
        return new Volley(level, owner, target, settings(stack), homing);
    }

    private static final class Volley implements Cast {
        private final ServerLevel level;
        private final LivingEntity owner;
        private final @Nullable LivingEntity target;
        private final List<DelayedShot> pending = new ArrayList<>();
        private final CustomSpellSettings settings;
        private final DanmakuOrientation orientation;
        private final boolean homing;
        private int step;
        private int age;
        private Vec3 targetPosition;

        Volley(ServerLevel level, LivingEntity owner, @Nullable LivingEntity target, CustomSpellSettings settings, boolean homing) {
            this.level = level;
            this.owner = owner;
            this.target = target;
            this.settings = settings;
            this.homing = homing;
            this.orientation = DanmakuOrientation.of(owner.getViewVector(1));
            if (target != null) targetPosition = center(target);
        }

        @Override
        public boolean tick() {
            if (!available(level, owner)) return true;
            if (target != null && available(level, target)) targetPosition = center(target);
            while (step < settings.steps() && age >= step * settings.delay()) fireStep(step++);
            pending.removeIf(this::retarget);
            age++;
            return step == settings.steps() && pending.isEmpty();
        }

        private void fireStep(int step) {
            Vec3 origin = center(owner);
            double offset = step - (settings.steps() - 1) * 0.5;
            double speed = settings.speed();
            for (int branch = 0; branch < settings.branches(); branch++) {
                double sweep = (branch - (settings.branches() - 1) * 0.5) * settings.branchAngle();
                Vec3 direction = orientation.rotate(sweep + offset * settings.stepAngle() + jitter(settings.angleJitter()),
                        offset * settings.rise() + jitter(settings.angleJitter()));
                if (homing) {
                    int turnTime = settings.turnTime();
                    Vec3 velocity = direction.scale(speed * 2);
                    shoot(origin, velocity, velocity.scale(-1.0 / turnTime), turnTime);
                    pending.add(new DelayedShot(age + turnTime, origin.add(direction.scale(speed * turnTime))));
                } else {
                    double progress = settings.steps() <= 1 ? 0 : (double) step / (settings.steps() - 1);
                    double speedAtStep = (speed + (settings.finalSpeed() - speed) * progress) * (1 + jitter(settings.speedJitter()));
                    shoot(origin, direction.scale(speedAtStep), Vec3.ZERO, flightTime(speedAtStep));
                }
            }
        }

        private boolean retarget(DelayedShot shot) {
            if (age < shot.tick) return false;
            if (targetPosition != null) {
                Vec3 direction = targetPosition.subtract(shot.origin).normalize();
                double speed = settings.speed();
                DanmakuBullet.shoot(level, owner,
                        new SpellTrajectory.CustomTurn(shot.origin, direction, speed, settings.turnTime()),
                        flightTime(speed), settings.shape(), settings.color());
            }
            return true;
        }

        private double jitter(double amount) {
            return amount == 0 ? 0 : (owner.getRandom().nextDouble() * 2 - 1) * amount;
        }

        private int flightTime(double speed) {
            double range = settings.range() * (1 + jitter(settings.rangeJitter()));
            return speed < 0.01 ? 80 : Math.min((int) Math.ceil(range / speed), 100);
        }

        private void shoot(Vec3 position, Vec3 velocity, Vec3 acceleration, int life) {
            DanmakuBullet.shoot(level, owner, position, velocity, acceleration, life, settings.shape().damage,
                    settings.shape(), settings.color(), true, true);
        }
    }

    private record DelayedShot(int tick, Vec3 origin) {
    }
}
