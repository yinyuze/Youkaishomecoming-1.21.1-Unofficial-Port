package dev.xkmc.youkaishomecoming.fabric.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.util.AirRandomPos;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.function.BooleanSupplier;

public final class ReturnToNestGoal extends Goal {
    private final PathfinderMob mob;
    private final YoukaiNest nest;
    private final BooleanSupplier available;
    private final YoukaiNavigation navigation;
    private @Nullable Path path;
    private boolean usesFlight;
    private long nextAttempt;

    public ReturnToNestGoal(PathfinderMob mob, YoukaiNest nest, YoukaiNavigation navigation, BooleanSupplier available) {
        this.mob = mob;
        this.nest = nest;
        this.available = available;
        this.navigation = navigation;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!canReturn() || mob.level().getGameTime() < nextAttempt) return false;
        nextAttempt = mob.level().getGameTime() + 20;
        var center = Vec3.atBottomCenterOf(mob.getRestrictCenter());
        if (!navigation.isFlying()) {
            path = findGroundPath(center);
            usesFlight = false;
            if (path != null) return true;
        }
        int bias = (int) Math.clamp(center.y - mob.getY(), -4, 4);
        path = findDirectPath(navigation.flight(), center, true);
        if (path == null) path = findPath(navigation.flight(), AirRandomPos.getPosTowards(mob, 8, 7, bias, center, Math.PI / 4), center);
        usesFlight = true;
        return path != null;
    }

    private @Nullable Path findGroundPath(Vec3 center) {
        var ground = mob.getNavigation();
        var direct = findDirectPath(ground, center, false);
        if (direct != null) return direct;
        for (int attempt = 0; attempt < 3; attempt++) {
            var candidate = findPath(ground, DefaultRandomPos.getPosTowards(mob, 8, 7, center, Math.PI / 4), center);
            if (candidate != null) return candidate;
        }
        return null;
    }

    private @Nullable Path findDirectPath(PathNavigation pathNavigation, Vec3 center, boolean flying) {
        var offset = center.subtract(mob.position());
        if (!flying) offset = offset.multiply(1, 0, 1);
        var direction = offset.normalize();
        for (int distance = Math.min(8, (int) Math.ceil(offset.length())); distance >= 2; distance -= 2) {
            var candidate = findPath(pathNavigation, mob.position().add(direction.scale(distance)), center);
            if (candidate != null) return candidate;
        }
        return null;
    }

    private @Nullable Path findPath(PathNavigation navigation, @Nullable Vec3 step, Vec3 center) {
        if (step == null || step.distanceToSqr(center) >= mob.distanceToSqr(center)) return null;
        var pos = BlockPos.containing(step);
        if (!mob.level().hasChunkAt(pos)) return null;
        var candidate = navigation.createPath(pos, 0);
        return candidate != null && candidate.canReach() && candidate.getNodeCount() > 1 ? candidate : null;
    }

    @Override
    public void start() {
        if (usesFlight) navigation.startFlight(true);
        var navigator = mob.getNavigation();
        if (navigator.moveTo(path, 1)) path = navigator.getPath();
        else path = null;
    }

    @Override
    public boolean canContinueToUse() {
        var navigation = mob.getNavigation();
        return canReturn() && path != null && navigation.getPath() == path && !navigation.isDone() && !navigation.isStuck();
    }

    @Override
    public void stop() {
        var navigation = mob.getNavigation();
        if (navigation.getPath() == path) navigation.stop();
        path = null;
    }

    private boolean canReturn() {
        return mob.getTarget() == null && available.getAsBoolean() && nest.shouldReturn(mob);
    }
}
