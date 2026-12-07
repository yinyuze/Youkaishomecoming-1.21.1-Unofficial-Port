package dev.xkmc.youkaishomecoming.fabric;

import cn.sh1rocu.touhoulittlemaid.api.event.ProjectileImpactEvent;
import com.github.tartaricacid.touhoulittlemaid.api.ILittleMaid;
import com.github.tartaricacid.touhoulittlemaid.api.task.IRangedAttackTask;
import com.github.tartaricacid.touhoulittlemaid.config.subconfig.MaidConfig;
import com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task.MaidAttackStrafingTask;
import com.github.tartaricacid.touhoulittlemaid.entity.item.AbstractEntityFromItem;
import com.github.tartaricacid.touhoulittlemaid.entity.misc.DefaultMonsterType;
import com.github.tartaricacid.touhoulittlemaid.entity.misc.MonsterType;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.projectile.EntityDanmaku;
import com.github.tartaricacid.touhoulittlemaid.entity.task.TaskDanmakuAttack;
import com.github.tartaricacid.touhoulittlemaid.entity.task.TaskManager;
import com.github.tartaricacid.touhoulittlemaid.init.InitSounds;
import com.github.tartaricacid.touhoulittlemaid.init.InitTaskData;
import com.github.tartaricacid.touhoulittlemaid.util.SoundUtil;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.behavior.StartAttacking;
import net.minecraft.world.entity.ai.behavior.StopAttackingIfTargetInvalid;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.Optional;

public final class MaidDanmakuCompat implements ILittleMaid {
    static final ResourceLocation TASK_ID = ResourceLocation.fromNamespaceAndPath("gensokyolegacy", "danmaku_attack");
    private static final TaskDanmakuAttack NATIVE_TASK = new TaskDanmakuAttack();

    @Override public void addMaidTask(TaskManager manager) {
        manager.add(new DanmakuTask());
        ProjectileImpactEvent.CALLBACK.register(event -> {
            if (event.getProjectile() instanceof EntityDanmaku projectile && projectile.getOwner() instanceof EntityMaid maid
                    && event.getRayTraceResult() instanceof EntityHitResult hit
                    && hit.getEntity() instanceof LivingEntity target && !canHit(maid, target)) event.setCanceled(true);
        });
    }

    static boolean isItemEntity(Entity entity) { return entity instanceof AbstractEntityFromItem; }

    static boolean canHit(@Nullable Entity owner, LivingEntity target) {
        return !(owner instanceof EntityMaid maid) || maid.level().isClientSide || allowedTarget(maid, target);
    }

    static boolean allowedTarget(EntityMaid maid, LivingEntity target) {
        if (target == maid || !target.isAlive() || MaidTargetRules.isProtected(target)
                || isItemEntity(target) || maid.isAlliedTo(target)) return false;
        var name = target.getCustomName();
        if (name != null && name.getString().startsWith("MaidNoAttack")) return false;

        var id = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType());
        String type = id.toString();
        if (MaidConfig.MAID_ATTACK_IGNORE.get().contains(type)
                || MaidConfig.MAID_RANGED_ATTACK_IGNORE.get().contains(type)) return false;

        var list = maid.getData(InitTaskData.ATTACK_LIST);
        var entry = list == null ? null : list.attackGroups().get(id);
        if (entry == MonsterType.HOSTILE) return true;
        if (entry == MonsterType.FRIENDLY || HomecomingConfig.maidDanmakuAttackListOnly()) return false;
        // Fabric characters extend Monster, while the NeoForge characters are neutral to maids by default.
        if (entry == null && !CharacterReputation.isCharacter(target)
                && DefaultMonsterType.getMonsterType(target) == MonsterType.HOSTILE) return true;
        var owner = maid.getOwnerUUID();
        return owner != null && maid.level() instanceof ServerLevel level && MaidDanmakuMemory.canAttack(level, owner, id);
    }

    private static final class DanmakuTask implements IRangedAttackTask {
        @Override public ResourceLocation getUid() { return TASK_ID; }
        @Override public MutableComponent getName() { return Component.translatable("task.gensokyolegacy.danmaku_attack"); }
        @Override public ItemStack getIcon() { return DanmakuItem.get(DanmakuShape.CIRCLE, DyeColor.CYAN).getDefaultInstance(); }
        @Override public List<String> getDescription(EntityMaid maid) { return List.of("task.touhou_little_maid.danmaku_attack.desc"); }
        @Override public List<Pair<String, java.util.function.Predicate<EntityMaid>>> getConditionDescription(EntityMaid maid) {
            return List.of(Pair.of("has_danmaku", DanmakuTask::hasWeapon));
        }
        @Override public @Nullable SoundEvent getAmbientSound(EntityMaid maid) {
            return SoundUtil.attackSound(maid, InitSounds.MAID_DANMAKU_ATTACK, 0.5f);
        }

        @Override public float searchRadius(EntityMaid maid) { return NATIVE_TASK.searchRadius(maid); }

        @Override public AABB searchDimension(EntityMaid maid) {
            var center = maid.hasRestriction() ? new AABB(maid.getRestrictCenter()) : maid.getBoundingBox();
            float range = searchRadius(maid);
            return hasWeapon(maid) ? center.inflate(range) : center.inflate(maid.getRestrictRadius(), 4, maid.getRestrictRadius());
        }

        @Override public boolean canSee(EntityMaid maid, LivingEntity target) {
            return inRange(maid, target) && maid.getSensing().hasLineOfSight(target);
        }

        @Override public boolean canAttack(EntityMaid maid, LivingEntity target) { return allowedTarget(maid, target); }

        @Override public boolean isWeapon(EntityMaid maid, ItemStack stack) { return isDanmaku(stack); }

        @Override public List<Pair<Integer, BehaviorControl<? super EntityMaid>>> createBrainTasks(EntityMaid maid) {
            return new ArrayList<>(List.of(Pair.of(5, startAttack()), Pair.of(5, stopAttack(maid)), Pair.of(5, moveToTarget()),
                    Pair.of(5, new MaidAttackStrafingTask()), Pair.of(5, new Shoot(this))));
        }

        @Override public List<Pair<Integer, BehaviorControl<? super EntityMaid>>> createRideBrainTasks(EntityMaid maid) {
            return new ArrayList<>(List.of(Pair.of(5, startAttack()), Pair.of(5, stopAttack(maid)), Pair.of(5, new Shoot(this))));
        }

        private BehaviorControl<EntityMaid> startAttack() {
            return StartAttacking.create(DanmakuTask::hasWeapon, maid -> {
                var attacker = maid.getLastHurtByMob();
                if (attacker != null && canAttack(maid, attacker) && canSee(maid, attacker)) return Optional.of(attacker);
                return maid.getBrain().getMemory(MemoryModuleType.NEAREST_LIVING_ENTITIES)
                        .flatMap(mobs -> mobs.stream().filter(target -> canAttack(maid, target) && canSee(maid, target)).findFirst());
            });
        }

        private BehaviorControl<EntityMaid> stopAttack(EntityMaid maid) {
            return StopAttackingIfTargetInvalid.create(target -> {
                if (!hasWeapon(maid) || !inRange(maid, target) || !canAttack(maid, target)) return true;
                var owner = maid.getOwnerUUID();
                if (owner != null && maid.level() instanceof ServerLevel level) {
                    MaidDanmakuMemory.keepEngaged(level, owner, EntityType.getKey(target.getType()));
                }
                return false;
            });
        }

        private BehaviorControl<EntityMaid> moveToTarget() {
            return BehaviorBuilder.create(builder -> builder.group(builder.present(MemoryModuleType.ATTACK_TARGET),
                    builder.registered(MemoryModuleType.WALK_TARGET)).apply(builder, (attack, walk) -> (level, maid, time) -> {
                var target = builder.get(attack);
                if (canSee(maid, target) || !maid.isWithinRestriction(target.blockPosition())) walk.erase();
                else walk.set(new WalkTarget(new EntityTracker(target, false), 0.6f, 0));
                return true;
            }));
        }

        private boolean inRange(EntityMaid maid, LivingEntity target) {
            double range = searchRadius(maid);
            return maid.level() == target.level() && maid.distanceToSqr(target) <= range * range;
        }

        @Override public void performRangedAttack(EntityMaid maid, LivingEntity target, float distanceFactor) {
            if (!(maid.level() instanceof ServerLevel level) || !canAttack(maid, target) || !canSee(maid, target)
                    || !(maid.getMainHandItem().getItem() instanceof DanmakuItem bullet)) return;
            int multiplier = switch (maid.getFavorabilityManager().getLevel()) {
                case 2 -> 2;
                case 3 -> 4;
                default -> 1;
            };
            bullet.shootFromMaid(level, maid, target, (float) maid.getAttributeValue(Attributes.ATTACK_DAMAGE) * multiplier);
        }

        private static boolean hasWeapon(EntityMaid maid) {
            if (isDanmaku(maid.getMainHandItem()) || isDanmaku(maid.getOffhandItem())) return true;
            var inventory = maid.getMaidInv();
            for (int i = 0; i < inventory.getSlots(); i++) if (isDanmaku(inventory.getStackInSlot(i))) return true;
            return false;
        }
    }

    private static boolean isDanmaku(ItemStack stack) {
        return stack.getItem() instanceof DanmakuItem || stack.getItem() instanceof CharacterSpellItem;
    }

    private static final class Shoot extends Behavior<EntityMaid> {
        private final DanmakuTask task;
        private CharacterSpellItem.Cast cast;
        private int castAge;
        private int nextSlot;
        private long shootAfter;

        Shoot(DanmakuTask task) {
            super(Map.of(MemoryModuleType.ATTACK_TARGET, MemoryStatus.VALUE_PRESENT));
            this.task = task;
        }

        @Override protected boolean checkExtraStartConditions(ServerLevel level, EntityMaid maid) {
            return canStillUse(level, maid, level.getGameTime());
        }

        @Override protected boolean canStillUse(ServerLevel level, EntityMaid maid, long time) {
            return DanmakuTask.hasWeapon(maid) && maid.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET)
                    .filter(enemy -> task.canAttack(maid, enemy) && task.canSee(maid, enemy)).isPresent();
        }

        @Override protected boolean timedOut(long time) { return false; }

        @Override protected void tick(ServerLevel level, EntityMaid maid, long time) {
            var target = maid.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElseThrow();
            maid.getLookControl().setLookAt(target);
            if (cast != null) {
                if (!cast.tick() && ++castAge < 60) return;
                cast = null;
                equipFromBackpack(maid, true);
            }
            if (!isDanmaku(maid.getMainHandItem())) {
                equipFromBackpack(maid, false);
                if (!isDanmaku(maid.getMainHandItem()) && isDanmaku(maid.getOffhandItem())) {
                    var held = maid.getMainHandItem();
                    maid.setItemInHand(InteractionHand.MAIN_HAND, maid.getOffhandItem());
                    maid.setItemInHand(InteractionHand.OFF_HAND, held);
                }
            }
            var stack = maid.getMainHandItem();
            if (stack.getItem() instanceof CharacterSpellItem spell) {
                cast = spell.createMaidCast(level, maid, target, stack);
                castAge = 0;
                if (cast == null) equipFromBackpack(maid, true);
            } else if (time >= shootAfter) {
                task.performRangedAttack(maid, target, 1);
                shootAfter = time + 20;
            }
        }

        @Override protected void stop(ServerLevel level, EntityMaid maid, long time) { cast = null; }

        private void equipFromBackpack(EntityMaid maid, boolean differentSpell) {
            var inventory = maid.getMaidInv();
            var held = maid.getMainHandItem();
            int chosen = -1;
            for (int i = 0; i < inventory.getSlots(); i++) {
                int slot = (nextSlot + i) % inventory.getSlots();
                var candidate = inventory.getStackInSlot(slot);
                if (candidate.getItem() instanceof CharacterSpellItem && (!differentSpell || candidate.getItem() != held.getItem())) {
                    chosen = slot;
                    break;
                }
                if (!differentSpell && chosen < 0 && candidate.getItem() instanceof DanmakuItem) chosen = slot;
            }
            if (chosen < 0) return;
            maid.setItemInHand(InteractionHand.MAIN_HAND, inventory.getStackInSlot(chosen));
            inventory.setStackInSlot(chosen, held);
            nextSlot = (chosen + 1) % inventory.getSlots();
        }
    }
}
