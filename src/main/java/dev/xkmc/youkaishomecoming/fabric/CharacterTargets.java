package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

final class CharacterTargets {
    private CharacterTargets() {}

    static boolean canHit(Entity owner, LivingEntity target) {
        if (!MaidTargetRules.canHit(owner, target)) return false;
        if (!(owner instanceof Mob mob)) return true;
        boolean rumia = mob instanceof RumiaEntity;
        boolean fairy = mob instanceof CirnoEntity || mob instanceof FairyAndMystiaEntity character
                && character.character() != FairyAndMystiaEntity.Character.MYSTIA;
        boolean reimu = mob instanceof ReimuEntity;
        boolean boss = mob instanceof YoukaiBossEntity;
        if (!rumia && !fairy && !reimu && !boss && !(mob instanceof FairyAndMystiaEntity)) return true;
        if (mob instanceof YoukaiBossEntity character && character.ignores(target)) return false;
        if (!target.canBeSeenAsEnemy() || target.getType() == net.minecraft.world.entity.EntityType.ENDER_DRAGON) return false;
        if (mob.getTarget() == target || mob.getLastHurtByMob() == target) return true;
        if (target instanceof Player player) return CharacterReputation.hostileTo(mob, player, fairy);
        if (reimu && ReimuEntity.isPrey(target)) return true;
        if (mob instanceof CirnoEntity && target instanceof net.minecraft.world.entity.animal.frog.Frog) return true;
        return fairy ? target instanceof Mob other && other.getTarget() != null : target instanceof Enemy;
    }
}
