package dev.xkmc.youkaishomecoming.fabric.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.pathfinder.FlyNodeEvaluator;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

import java.util.function.BiConsumer;

public final class YoukaiNavigation {
    private static final int COMBAT_GROUND_DEPTH = 5;
    private static final int COMBAT_HEIGHT = 3;

    private final PathfinderMob mob;
    private final BiConsumer<MoveControl, PathNavigation> install;
    private final MoveControl walkingControl;
    private final FlyingMoveControl flyingControl;
    private final GroundPathNavigation ground;
    private final FlyingPathNavigation air;
    private boolean flying;
    private boolean temporary;
    private int ticksOffGround;

    public YoukaiNavigation(PathfinderMob mob, BiConsumer<MoveControl, PathNavigation> install) {
        this.mob = mob;
        this.install = install;
        walkingControl = new MoveControl(mob);
        flyingControl = new FlyingMoveControl(mob, 10, false) {
            @Override public void tick() {
                super.tick();
                // Combat height is controlled separately, including when no path is active.
                if (!temporary) mob.setNoGravity(true);
            }
        };
        ground = new GroundPathNavigation(mob, mob.level()) {
            @Override public boolean moveTo(double x, double y, double z, double speed) {
                return moveTo(x, y, z, 1, speed);
            }

            @Override public boolean moveTo(double x, double y, double z, int accuracy, double speed) {
                boolean moved = super.moveTo(x, y, z, accuracy, speed);
                if (path != null && path.canReach()) {
                    if (moved) return true;
                    if ((!isDone() && !isStuck()) || (!mob.onGround() && ticksOffGround < 20)) return false;
                }
                startFlight(true);
                return air.moveTo(x, y, z, accuracy, speed);
            }

            @Override public boolean moveTo(Entity target, double speed) {
                boolean moved = super.moveTo(target, speed);
                if (path != null && path.canReach()) {
                    if (moved) return true;
                    if ((!isDone() && !isStuck()) || (target.onGround() && !mob.onGround() && ticksOffGround < 20)) return false;
                }
                startFlight(true);
                return air.moveTo(target, speed);
            }

            @Override protected PathFinder createPathFinder(int maxVisitedNodes) {
                nodeEvaluator = new WalkNodeEvaluator() {
                    @Override public PathType getPathType(PathfindingContext context, int x, int y, int z) {
                        return avoidOpenTrapdoors(super.getPathType(context, x, y, z), context, x, y, z);
                    }
                };
                return new PathFinder(nodeEvaluator, maxVisitedNodes);
            }
        };
        ground.setCanPassDoors(true);
        ground.setCanOpenDoors(true);
        ground.setCanFloat(true);
        air = new FlyingPathNavigation(mob, mob.level()) {
            @Override protected PathFinder createPathFinder(int maxVisitedNodes) {
                nodeEvaluator = new FlyNodeEvaluator() {
                    @Override public PathType getPathType(PathfindingContext context, int x, int y, int z) {
                        return avoidOpenTrapdoors(super.getPathType(context, x, y, z), context, x, y, z);
                    }
                };
                return new PathFinder(nodeEvaluator, maxVisitedNodes);
            }
        };
        air.setCanPassDoors(false);
        air.setCanFloat(true);
        install.accept(walkingControl, ground);
    }

    public FlyingPathNavigation flight() {
        return air;
    }

    public boolean isFlying() {
        return flying;
    }

    public void startFlight(boolean temporary) {
        if (flying && !this.temporary && temporary) return;
        this.temporary = temporary;
        mob.setNoGravity(true);
        if (flying) return;
        ground.stop();
        install.accept(flyingControl, air);
        flying = true;
    }

    public void walk() {
        if (!flying) return;
        air.stop();
        install.accept(walkingControl, ground);
        mob.setNoGravity(false);
        mob.setYya(0);
        mob.setXxa(0);
        mob.setZza(0);
        temporary = false;
        flying = false;
        ticksOffGround = 0;
    }

    public void tick() {
        if (temporary && (air.isDone() || air.isStuck())) walk();
        if (!flying) ticksOffGround = mob.onGround() ? 0 : ticksOffGround + 1;
        if (!mob.onGround() && mob.getDeltaMovement().y < 0 && !temporary
                && (flying || ground.isDone() || ground.isStuck())) {
            mob.setDeltaMovement(mob.getDeltaMovement().multiply(1, mob.isAggressive() ? 0.6 : 0.8, 1));
        }
    }

    public void updateCombatFlight(LivingEntity target) {
        if (target == null) {
            if (flying && !temporary) walk();
            return;
        }
        startFlight(false);
        boolean high = aboveGround();
        var velocity = mob.getDeltaMovement();
        double difference = target.getEyeY() + (high ? 0 : COMBAT_HEIGHT) - mob.getEyeY();
        double oldY = velocity.y;
        double lift = oldY * 0.5 + difference * 0.02;
        double newY = oldY;
        if (difference > 0.5) newY = Math.max(oldY, lift);
        if (difference < (high ? 0 : -0.5)) {
            if (difference < -1) newY = Math.min(oldY, lift);
            else if (high) newY = Math.min(oldY, -0.01);
        }
        mob.setDeltaMovement(velocity.x, newY, velocity.z);
        if (newY > 0 && mob.onGround()) mob.hasImpulse = true;
    }

    private boolean aboveGround() {
        BlockPos ground = mob.getOnPos();
        for (int offset = 0; offset < COMBAT_GROUND_DEPTH; offset++) {
            if (!mob.level().getBlockState(ground.below(offset)).isAir()) return false;
        }
        return true;
    }

    private static PathType avoidOpenTrapdoors(PathType type, PathfindingContext context, int x, int y, int z) {
        if (type != PathType.TRAPDOOR && type != PathType.DANGER_TRAPDOOR) return type;
        var state = context.getBlockState(new BlockPos(x, y, z));
        return state.getBlock() instanceof TrapDoorBlock && state.getValue(TrapDoorBlock.OPEN) ? PathType.BLOCKED : type;
    }
}
