package dev.xkmc.youkaishomecoming.fabric;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;

public final class MaidTargetRules {
    private static final boolean MAID_LOADED = FabricLoader.getInstance().isModLoaded("touhou_little_maid");

    private MaidTargetRules() {}

    static void register() {
        if (MAID_LOADED) ServerTickEvents.END_SERVER_TICK.register(MaidDanmakuMemory::prune);
    }

    public static void recordAttack(LivingEntity target, DamageSource source, float damage) {
        if (!MAID_LOADED || damage <= 0 || !(source.getEntity() instanceof ServerPlayer player)
                || source.is(DamageTypes.THORNS) || isProtected(target) || MaidDanmakuCompat.isItemEntity(target)) return;
        var type = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType());
        MaidDanmakuMemory.recordAttack(player.serverLevel(), player.getUUID(), type);
    }

    static boolean isProtected(LivingEntity target) {
        return target instanceof Player || target instanceof ArmorStand
                || target instanceof TamableAnimal tame && tame.getOwnerUUID() != null;
    }

    static boolean canHit(Entity owner, LivingEntity target) {
        return !MAID_LOADED || MaidDanmakuCompat.canHit(owner, target);
    }
}
