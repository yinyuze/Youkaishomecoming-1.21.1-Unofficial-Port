package dev.xkmc.youkaishomecoming.fabric;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

final class DanmakuDamage {
    private static final TagKey<DamageType> DANMAKU =
            TagKey.create(Registries.DAMAGE_TYPE, YoukaisHomecoming.id("danmaku"));
    static final ResourceKey<DamageType> ORDINARY =
            ResourceKey.create(Registries.DAMAGE_TYPE, YoukaisHomecoming.id("danmaku"));
    static final ResourceKey<DamageType> ABYSSAL =
            ResourceKey.create(Registries.DAMAGE_TYPE, YoukaisHomecoming.id("abyssal_danmaku"));

    private DanmakuDamage() {
    }

    private static final net.minecraft.tags.TagKey<DamageType> MAGIC = net.minecraft.tags.TagKey.create(
            Registries.DAMAGE_TYPE, net.minecraft.resources.ResourceLocation.parse("c:is_magic"));

    static boolean isMagic(DamageSource source) { return isDanmaku(source) || source.is(MAGIC)
            || source.is(net.minecraft.world.damagesource.DamageTypes.MAGIC) || source.is(net.minecraft.world.damagesource.DamageTypes.INDIRECT_MAGIC); }

    static boolean isDanmaku(DamageSource source) { return source.is(DANMAKU); }

    static boolean tryHit(LivingEntity target, Entity projectile, @Nullable Entity owner, float amount) {
        var lastDamage = target.getLastDamageSource();
        if (lastDamage != null && lastDamage.is(DANMAKU)
                && target.tickCount - target.getLastHurtByMobTimestamp() < 5) return false;
        if (target instanceof Player player && DanmakuBattle.intercept(player, owner)) return false;
        boolean hit = target.hurt(source(projectile, owner), amount);
        if (hit && owner instanceof YoukaiBossEntity boss) boss.onDanmakuHit(target);
        return hit;
    }

    private static DamageSource source(Entity projectile, @Nullable Entity owner) {
        boolean abyssal = ReimuHairbandItem.isWornBy(owner)
                || owner instanceof ReimuEntity && projectile instanceof DanmakuBullet bullet
                && (bullet.color() == net.minecraft.world.item.DyeColor.BLUE || bullet.color() == net.minecraft.world.item.DyeColor.YELLOW);
        var type = abyssal ? ABYSSAL : ORDINARY;
        var damageTypes = projectile.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
        return new DamageSource(damageTypes.getHolderOrThrow(type), projectile, owner);
    }
}
