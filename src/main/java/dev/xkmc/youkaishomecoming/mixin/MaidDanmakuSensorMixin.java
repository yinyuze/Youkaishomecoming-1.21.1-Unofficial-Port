package dev.xkmc.youkaishomecoming.mixin;

import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.sensor.MaidNearestLivingEntitySensor;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.xkmc.youkaishomecoming.compat.touhoulittlemaid.MaidDanmakuTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;
import java.util.function.Predicate;

@Mixin(MaidNearestLivingEntitySensor.class)
public abstract class MaidDanmakuSensorMixin {

    // Early maid versions do not consult IMaidTask for the sensor's search box.
    @WrapOperation(method = "doTick(Lnet/minecraft/server/level/ServerLevel;"
            + "Lcom/github/tartaricacid/touhoulittlemaid/entity/passive/EntityMaid;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;"
                    + "getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;"
                    + "Ljava/util/function/Predicate;)Ljava/util/List;"), require = 1)
    private <T extends Entity> List<T> youkaishomecoming$useDanmakuRange(
            ServerLevel level, Class<T> type, AABB box, Predicate<? super T> filter,
            Operation<List<T>> original, ServerLevel world, EntityMaid maid) {
        if (maid.getTask() instanceof MaidDanmakuTask task &&
                maid.getScheduleDetail() == Activity.WORK && task.canUseDanmaku(maid)) {
            box = task.searchDimension(maid);
        }
        return original.call(level, type, box, filter);
    }
}
