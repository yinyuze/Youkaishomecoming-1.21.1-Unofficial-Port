package dev.xkmc.youkaishomecoming.content.entity.characters.rumia;

import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.util.AirRandomPos;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.api.core.behaviour.ExtendedBehaviour;
import net.tslat.smartbrainlib.object.MemoryTest;
import net.tslat.smartbrainlib.util.BrainUtils;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class RumiaReturnToNestTask extends ExtendedBehaviour<RumiaEntity> {

    private static final MemoryTest MEMORY_REQUIREMENTS = MemoryTest.builder(3)
            .usesMemory(MemoryModuleType.WALK_TARGET)
            .noMemory(MemoryModuleType.ATTACK_TARGET)
            .noMemory(MemoryModuleType.TEMPTING_PLAYER);

    @Nullable
    private WalkTarget returnTarget;

    public RumiaReturnToNestTask() {
        noTimeout();
    }

    @Override
    protected List<Pair<MemoryModuleType<?>, MemoryStatus>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, RumiaEntity rumia) {
        if (!rumia.shouldReturnToNest()) return false;

        var center = Vec3.atBottomCenterOf(rumia.getRestrictCenter());
        Vec3 next = rumia.navCtrl.isFlying() ? null
                : DefaultRandomPos.getPosTowards(rumia, 8, 7, center, Math.PI / 4);
        if (next == null || !level.hasChunkAt(BlockPos.containing(next))) {
            // Falling back to an air waypoint lets the existing navigator switch to flight.
            int verticalBias = (int) Math.clamp(center.y - rumia.getY(), -4, 4);
            next = AirRandomPos.getPosTowards(rumia, 8, 7, verticalBias, center, Math.PI / 4);
        }
        if (next == null || !level.hasChunkAt(BlockPos.containing(next))) {
            cooldownFinishedAt = level.getGameTime() + 20;
            return false;
        }
        returnTarget = new WalkTarget(next, 1, 0);
        return true;
    }

    @Override
    protected void start(RumiaEntity rumia) {
        // The core movement task repaths when the walk target changes.
        BrainUtils.setMemory(rumia, MemoryModuleType.WALK_TARGET, returnTarget);
    }

    @Override
    protected boolean shouldKeepRunning(RumiaEntity rumia) {
        return rumia.shouldReturnToNest()
                && !BrainUtils.hasMemory(rumia, MemoryModuleType.ATTACK_TARGET)
                && !BrainUtils.hasMemory(rumia, MemoryModuleType.TEMPTING_PLAYER)
                && returnTarget == BrainUtils.getMemory(rumia, MemoryModuleType.WALK_TARGET);
    }

    @Override
    protected void stop(RumiaEntity rumia) {
        if (returnTarget != null && returnTarget == BrainUtils.getMemory(rumia, MemoryModuleType.WALK_TARGET)) {
            BrainUtils.clearMemory(rumia, MemoryModuleType.WALK_TARGET);
        }
        returnTarget = null;
    }
}
