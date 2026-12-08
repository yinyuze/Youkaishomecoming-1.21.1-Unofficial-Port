package dev.xkmc.youkaishomecoming.compat.touhoulittlemaid;

import com.github.tartaricacid.touhoulittlemaid.api.task.IRangedAttackTask;
import com.github.tartaricacid.touhoulittlemaid.config.subconfig.MaidConfig;
import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task.MaidAttackStrafingTask;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.init.InitSounds;
import com.github.tartaricacid.touhoulittlemaid.util.SoundUtil;
import com.google.common.collect.Lists;
import com.mojang.datafixers.util.Pair;
import dev.xkmc.danmakuapi.content.entity.ItemBulletEntity;
import dev.xkmc.danmakuapi.content.item.DanmakuItem;
import dev.xkmc.danmakuapi.content.item.SpellItem;
import dev.xkmc.danmakuapi.init.registrate.DanmakuEntities;
import dev.xkmc.danmakuapi.init.registrate.DanmakuItems;
import dev.xkmc.youkaishomecoming.init.GensokyoLegacy;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.StartAttacking;
import net.minecraft.world.entity.ai.behavior.StopAttackingIfTargetInvalid;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;

public class MaidDanmakuTask implements IRangedAttackTask {

    private static final ResourceLocation UID = GensokyoLegacy.loc("danmaku_attack");
    private static final String ORIGINAL_LANG_KEY = "task.touhou_little_maid.danmaku_attack";
    private static final int DEFAULT_RANGE = 64;
    private static final double BULLET_SPEED = 0.8;
    private static final @Nullable Field RANGE_CONFIG = findRangeConfig();

    @Override
    public ResourceLocation getUid() {
        return UID;
    }

    @Override
    public List<String> getDescription(EntityMaid maid) {
        return List.of(ORIGINAL_LANG_KEY + ".desc");
    }

    @Override
    public ItemStack getIcon() {
        return DanmakuItems.Bullet.CIRCLE.get(DyeColor.CYAN).asStack();
    }

    @Nullable
    @Override
    public SoundEvent getAmbientSound(EntityMaid maid) {
        return SoundUtil.attackSound(maid, InitSounds.MAID_DANMAKU_ATTACK.get(), 0.5f);
    }

    @Override
    public List<Pair<Integer, BehaviorControl<? super EntityMaid>>> createBrainTasks(EntityMaid maid) {
        BehaviorControl<EntityMaid> startTask = StartAttacking.create(this::canUseDanmaku, this::findTarget);
        BehaviorControl<EntityMaid> stopTask = stopAttack(maid);
        BehaviorControl<EntityMaid> moveTask = createMoveTask();
        BehaviorControl<EntityMaid> strafeTask = new MaidAttackStrafingTask();
        BehaviorControl<EntityMaid> shootTask = new MaidDanmakuShootTask();
        return Lists.newArrayList(
                Pair.of(5, startTask),
                Pair.of(5, stopTask),
                Pair.of(5, moveTask),
                Pair.of(5, strafeTask),
                Pair.of(5, shootTask)
        );
    }

    @Override
    public List<Pair<Integer, BehaviorControl<? super EntityMaid>>> createRideBrainTasks(EntityMaid maid) {
        BehaviorControl<EntityMaid> startTask = StartAttacking.create(this::canUseDanmaku, this::findTarget);
        BehaviorControl<EntityMaid> stopTask = stopAttack(maid);
        BehaviorControl<EntityMaid> shootTask = new MaidDanmakuShootTask();
        return Lists.newArrayList(
                Pair.of(5, startTask),
                Pair.of(5, stopTask),
                Pair.of(5, shootTask)
        );
    }

    private Optional<? extends LivingEntity> findTarget(EntityMaid maid) {
        var conditions = TargetingConditions.forCombat().range(searchRadius(maid));
        var attacker = maid.getLastHurtByMob();
        if (attacker != null && conditions.test(maid, attacker)) return Optional.of(attacker);
        return maid.getBrain().getMemory(MemoryModuleType.NEAREST_LIVING_ENTITIES)
                .flatMap(mobs -> mobs.stream().filter(target -> conditions.test(maid, target)).findFirst());
    }

    private BehaviorControl<EntityMaid> stopAttack(EntityMaid maid) {
        return StopAttackingIfTargetInvalid.create(target -> {
            if (!canUseDanmaku(maid) || !isWithinDanmakuRange(maid, target) || !canAttack(maid, target)) return true;
            var owner = maid.getOwnerUUID();
            if (owner != null && maid.level() instanceof ServerLevel level) {
                MaidDanmakuMemory.keepEngaged(level, owner, EntityType.getKey(target.getType()));
            }
            return false;
        });
    }

    private BehaviorControl<EntityMaid> createMoveTask() {
        return BehaviorBuilder.create(instance -> instance.group(
                instance.present(MemoryModuleType.ATTACK_TARGET),
                instance.registered(MemoryModuleType.WALK_TARGET)
        ).apply(instance, (attackTarget, walkTarget) -> (level, maid, time) -> {
            var target = instance.get(attackTarget);
            if (canSee(maid, target) || !maid.isWithinRestriction(target.blockPosition())) {
                walkTarget.erase();
            } else {
                walkTarget.set(new WalkTarget(new EntityTracker(target, false), 0.6f, 0));
            }
            return true;
        }));
    }

    @Override
    public boolean canAttack(EntityMaid maid, LivingEntity target) {
        return MaidDanmakuTargets.canAttack(maid, target);
    }

    // These range and visibility hooks are called by newer maid versions.
    public boolean canSee(EntityMaid maid, LivingEntity target) {
        return TargetingConditions.forCombat().range(searchRadius(maid)).test(maid, target);
    }

    public AABB searchDimension(EntityMaid maid) {
        var center = maid.hasRestriction() ? new AABB(maid.getRestrictCenter()) : maid.getBoundingBox();
        float range = searchRadius(maid);
        return canUseDanmaku(maid) ? center.inflate(range) : center.inflate(maid.getRestrictRadius(), 4, maid.getRestrictRadius());
    }

    public float searchRadius(EntityMaid maid) {
        if (RANGE_CONFIG != null) {
            try {
                if (RANGE_CONFIG.get(null) instanceof ModConfigSpec.IntValue range) return range.get();
            } catch (IllegalAccessException e) {
                throw new IllegalStateException("Cannot read Touhou Little Maid's DanmakuRange", e);
            }
        }
        return DEFAULT_RANGE;
    }

    private static @Nullable Field findRangeConfig() {
        try {
            return MaidConfig.class.getField("DANMAKU_RANGE");
        } catch (NoSuchFieldException e) {
            return null;
        }
    }

    private boolean isWithinDanmakuRange(EntityMaid maid, LivingEntity target) {
        double range = searchRadius(maid);
        return maid.distanceToSqr(target) <= range * range;
    }

    @Override
    public void performRangedAttack(EntityMaid shooter, LivingEntity target, float distanceFactor) {
        if (!canAttack(shooter, target) || !isWithinDanmakuRange(shooter, target)) return;
        ItemStack stack = shooter.getMainHandItem();
        ItemStack bulletStack;
        if (stack.getItem() instanceof SpellItem spell) {
            // 符卡：用其对应的弹药类型作为弹幕外观
            var inv = shooter.getMaidInv();
            bulletStack = ItemStack.EMPTY;
            for (int i = 0; i < inv.getSlots(); i++) {
                if (spell.getAllSupportedProjectiles().test(inv.getStackInSlot(i))) {
                    bulletStack = inv.getStackInSlot(i).copy();
                    break;
                }
            }
            if (bulletStack.isEmpty()) bulletStack = stack.copy();
        } else if (stack.getItem() instanceof DanmakuItem) {
            bulletStack = stack.copy();
        } else {
            return;
        }

        double dx = target.getX() - shooter.getX();
        double dy = target.getY(0.5) - shooter.getEyeY();
        double dz = target.getZ() - shooter.getZ();
        Vec3 aim = new Vec3(dx, dy, dz);
        Vec3 vec = aim.normalize().scale(BULLET_SPEED);

        ItemBulletEntity bullet = new ItemBulletEntity(DanmakuEntities.ITEM_DANMAKU.get(), shooter, shooter.level());
        bullet.setItem(bulletStack);
        float dmg = (float) shooter.getAttributeValue(Attributes.ATTACK_DAMAGE);
        dmg *= getFavorabilityMultiplier(shooter);
        int life = Math.max(60, (int) Math.ceil(aim.length() / BULLET_SPEED) + 10);
        bullet.setup(dmg, life, true, true, vec);
        shooter.level().addFreshEntity(bullet);
    }

    public static int getFavorabilityMultiplier(EntityMaid maid) {
        int level = maid.getFavorabilityManager().getLevel();
        return switch (level) {
            case 1 -> 1;
            case 2 -> 2;
            case 3 -> 4;
            default -> 1;
        };
    }

    public boolean canUseDanmaku(EntityMaid maid) {
        if (isDanmakuOrSpell(maid.getMainHandItem())) return true;
        var inv = maid.getMaidInv();
        for (int i = 0; i < inv.getSlots(); i++) {
            if (isDanmakuOrSpell(inv.getStackInSlot(i))) return true;
        }
        // 也检查手持物品栏（handsInvWrapper 可能和 getMaidInv 不同）
        for (var hand : net.minecraft.world.InteractionHand.values()) {
            if (isDanmakuOrSpell(maid.getItemInHand(hand))) return true;
        }
        return false;
    }

    private static boolean isDanmakuOrSpell(ItemStack stack) {
        return stack.getItem() instanceof DanmakuItem || stack.getItem() instanceof SpellItem;
    }

}
