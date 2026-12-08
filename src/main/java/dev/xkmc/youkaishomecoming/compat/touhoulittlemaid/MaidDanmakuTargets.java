package dev.xkmc.youkaishomecoming.compat.touhoulittlemaid;

import com.github.tartaricacid.touhoulittlemaid.config.subconfig.MaidConfig;
import com.github.tartaricacid.touhoulittlemaid.entity.item.AbstractEntityFromItem;
import com.github.tartaricacid.touhoulittlemaid.entity.misc.DefaultMonsterType;
import com.github.tartaricacid.touhoulittlemaid.entity.misc.MonsterType;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.init.InitTaskData;
import dev.xkmc.youkaishomecoming.init.data.GLModConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.entity.PartEntity;
import org.jetbrains.annotations.Nullable;

public final class MaidDanmakuTargets {

    private MaidDanmakuTargets() {
    }

    static void recordOwnerAttack(ServerPlayer player, LivingEntity target) {
        if (isProtectedEntity(target)) return;
        var type = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType());
        MaidDanmakuMemory.recordAttack(player.serverLevel(), player.getUUID(), type);
    }

    public static boolean canHit(@Nullable Entity owner, Entity hit) {
        if (!(owner instanceof EntityMaid maid) || maid.level().isClientSide()) return true;
        while (hit instanceof PartEntity<?> part) {
            hit = part.getParent();
        }
        return hit instanceof LivingEntity target && canAttack(maid, target);
    }

    public static boolean canAttack(EntityMaid maid, LivingEntity target) {
        if (target == maid || !target.isAlive() || isProtectedEntity(target) || maid.isAlliedTo(target)) {
            return false;
        }
        var name = target.getCustomName();
        if (name != null && name.getString().startsWith("MaidNoAttack")) return false;

        var id = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType());
        String type = id.toString();
        if (MaidConfig.MAID_ATTACK_IGNORE.get().contains(type) ||
                MaidConfig.MAID_RANGED_ATTACK_IGNORE.get().contains(type)) {
            return false;
        }

        var data = maid.getData(InitTaskData.ATTACK_LIST);
        var entry = data == null ? null : data.attackGroups().get(id);
        if (entry == MonsterType.HOSTILE) return true;
        if (entry == MonsterType.FRIENDLY || (entry == null && GLModConfig.SERVER.maidDanmakuAttackListOnly.get())) {
            return false;
        }
        if (entry == null && DefaultMonsterType.getMonsterType(target) == MonsterType.HOSTILE) return true;

        var owner = maid.getOwnerUUID();
        return owner != null && maid.level() instanceof ServerLevel level && MaidDanmakuMemory.canAttack(level, owner, id);
    }

    private static boolean isProtectedEntity(LivingEntity target) {
        return target instanceof Player || target instanceof ArmorStand || target instanceof AbstractEntityFromItem ||
                target instanceof TamableAnimal tame && tame.getOwnerUUID() != null;
    }
}
