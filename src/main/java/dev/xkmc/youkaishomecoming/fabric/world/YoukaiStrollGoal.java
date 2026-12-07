package dev.xkmc.youkaishomecoming.fabric.world;

import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.function.BooleanSupplier;

public final class YoukaiStrollGoal extends Goal {
    private static final float WALK_SPEED = 0.8f;
    private final PathfinderMob mob;
    private final BooleanSupplier available;
    private Vec3 destination;
    private long resumeAt;
    private long pathEndsAt;

    public YoukaiStrollGoal(PathfinderMob mob, BooleanSupplier available) {
        this.mob = mob;
        this.available = available;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        long time = mob.level().getGameTime();
        if (!canStroll() || !mob.onGround() || !mob.getNavigation().isDone() || time < resumeAt) return false;
        if (mob.getRandom().nextBoolean()) {
            resumeAt = time + mob.getRandom().nextInt(30, 60);
            return false;
        }
        // NeoForge's characters use the neutral PathfinderMob score for candidate destinations.
        destination = LandRandomPos.getPos(mob, 10, 7, pos -> 0);
        if (destination != null) return true;
        resumeAt = time + 20;
        return false;
    }

    @Override
    public void start() {
        mob.getNavigation().moveTo(destination.x, destination.y, destination.z, 0, WALK_SPEED);
        if (mob.getNavigation().getPath() == null) {
            Vec3 step = DefaultRandomPos.getPosTowards(mob, 10, 7, destination, Math.PI / 2);
            if (step != null) mob.getNavigation().moveTo(step.x, step.y, step.z, 0, 1);
        }
        pathEndsAt = mob.level().getGameTime() + mob.getRandom().nextInt(150, 250);
    }

    @Override
    public boolean canContinueToUse() {
        return canStroll() && mob.level().getGameTime() < pathEndsAt && !mob.getNavigation().isDone()
                && !mob.getNavigation().isStuck();
    }

    @Override
    public void stop() {
        if (mob.getNavigation().isStuck()) resumeAt = mob.level().getGameTime() + mob.getRandom().nextInt(40);
        mob.getNavigation().stop();
    }

    private boolean canStroll() {
        return available.getAsBoolean() && !mob.hasControllingPassenger();
    }
}
